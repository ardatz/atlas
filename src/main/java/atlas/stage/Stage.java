package atlas.stage;

import atlas.Atlas;
import atlas.Mats;
import atlas.Motion;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;

/**
 * The world behind every menu. Screens say where the camera should be; the camera flies there with momentum, so a
 * screen that is left half way is simply a change of course.
 */
public final class Stage {
    static final ExecutorService WORKER = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "Atlas world builder");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY + 1);
        return t;
    });

    /** Overrides the time of day, 0 to 24; negative follows the clock. */
    public static float hour = -1.0f;

    private static final View VIEW = new View();
    private static final Paint PAINT = new Paint();
    private static final List<Prop> PROPS = new ArrayList<>();
    private static final List<Model> LOADING = new ArrayList<>();
    private static Map<String, Grid.Uv> uvs;
    private static Model land;
    private static int generation;
    private static boolean failed;
    private static Boolean possible;

    // the camera: position (3), target (3), field of view, focus, blur
    private static final float[] CAM = new float[9];
    private static final float[] SPEED = new float[9];
    private static float[] light;
    private static Place place = Place.HOME;
    private static final float[] OFFSET = new float[6];
    private static boolean placed;
    private static float shown;
    private static float dark;
    private static float darkTo;
    private static float whole;
    private static float wholeTo;
    private static float leanX;
    private static float leanY;
    private static final float[] TORCH = new float[4];
    private static long wanted = -10;
    private static long moved = -1;
    private static boolean paint;
    /** A camera led by hand for this frame, and where it stood when that began. */
    private static final float[] RAIL = new float[9];
    private static final float[] FROM = new float[9];
    private static long railed = -10;
    private static float grip;
    /** Inside a portal: the way covered, and how bright its end is. */
    private static float holeWay;
    private static float holeLight;
    private static boolean wasHole;
    private static long painted = -10;
    private static float guiWidth;
    private static float guiHeight;

    private Stage() {
    }

    // ---- what screens use ----------------------------------------------------------------------------------------------

    /** Sends the camera somewhere; calling it every frame with the same place is free. */
    public static void go(Place to) {
        go(to, 0, 0, 0, 0, 0, 0);
    }

    /** The same, moved by a few blocks: eye first, then what it looks at. */
    public static void go(Place to, float ex, float ey, float ez, float tx, float ty, float tz) {
        place = to;
        OFFSET[0] = ex;
        OFFSET[1] = ey;
        OFFSET[2] = ez;
        OFFSET[3] = tx;
        OFFSET[4] = ty;
        OFFSET[5] = tz;
    }

    /** Leads the camera by hand in this frame; {@code hold} from where it was, 0, to exactly there, 1. */
    public static void rail(float hold, float ex, float ey, float ez, float tx, float ty, float tz, float fov, float focus, float blur) {
        long f = Motion.frameId();
        if (f - railed > 5) {
            System.arraycopy(CAM, 0, FROM, 0, 9);
        }
        railed = f;
        grip = hold;
        float[] v = {ex, ey, ez, tx, ty, tz, fov, focus, blur};
        System.arraycopy(v, 0, RAIL, 0, 9);
    }

    /** What the inside of a portal looks like: how far one has come, and how much light comes from its end. */
    public static void hole(float way, float light) {
        holeWay = way;
        holeLight = light;
    }

    /** Whether the graphics driver took the inside of a portal. */
    public static boolean deep() {
        return !failed && uvs != null && RenderSystem.getCompiledPipelineNullable(Pipes.HOLE) != null;
    }

    public static Place place() {
        return place;
    }

    /** How far the picture is out of focus behind panels full of text, and how dark. */
    public static void veil(float blur, float darkness) {
        wholeTo = blur;
        darkTo = darkness;
    }

    /** A push that dies away: buttons, landings. */
    public static void shove(float x, float y, float z) {
        if (!Motion.reduced()) {
            SPEED[0] += x;
            SPEED[1] += y;
            SPEED[2] += z;
        }
    }

    public static boolean alive() {
        return !failed && uvs != null && land != null && shown > 0.0f;
    }

    /** 0 while the land is still empty, 1 when its last block has landed. */
    public static float arrived() {
        return failed ? 1.0f : Motion.clamp01(shown / 170.0f);
    }

    /** A new thing for the world, meshed in the background. */
    public static Prop prop(Supplier<?> source, float ox, float oy, float oz) {
        @SuppressWarnings("unchecked")
        Supplier<Grid> s = (Supplier<Grid>) source;
        Model m = new Model(s, uvs, 32, ox, oy, oz, false);
        LOADING.add(m);
        return new Prop(m);
    }

    /** Whether things can be made yet: the textures have to be there first. */
    public static boolean ready() {
        return uvs != null && !failed;
    }

    /** Changes whenever everything made before has to be made again. */
    public static int generation() {
        return generation;
    }

    /** Puts a prop into this frame. */
    public static void add(Prop p) {
        if (p != null && p.model.ready()) {
            PROPS.add(p.done());
        }
    }

    public static void drop(Prop p) {
        if (p != null) {
            LOADING.remove(p.model);
            p.model.close();
        }
    }

    /** Where a point of the world is on the screen: x, y and distance; false when it is behind the camera. */
    public static boolean project(float x, float y, float z, float[] out) {
        Vector4f v = SCRATCH.set(x - VIEW.eye.x, y - VIEW.eye.y, z - VIEW.eye.z, 1.0f).mul(VIEW.viewProj);
        if (v.w <= 0.1f) {
            return false;
        }
        out[0] = (v.x / v.w * 0.5f + 0.5f) * guiWidth;
        out[1] = (0.5f - v.y / v.w * 0.5f) * guiHeight;
        out[2] = v.w;
        return true;
    }

    /** Whether the land around the ledge stands. */
    static boolean landed() {
        return land != null && land.grid != null && shown > 45;
    }

    static float ground(int x, int z) {
        return land.grid.top(x, z) + 1;
    }

    /** Interface pixels per block at a distance. */
    public static float scaleAt(float distance) {
        return guiHeight * 0.5f / (float) Math.tan(Math.toRadians(CAM[6]) * 0.5) / Math.max(0.1f, distance);
    }

    private static final Vector4f SCRATCH = new Vector4f();

    // ---- every frame ---------------------------------------------------------------------------------------------------

    /** Called while resources load and whenever the pointer moves over a menu; draws the world as a backdrop. */
    public static void show(GuiGraphicsExtractor g, int width, int height, float mouseX, float mouseY) {
        guiWidth = width;
        guiHeight = height;
        boolean hole = place == Place.HOLE;
        if (!hole || Minecraft.getInstance().gui.overlay() == null) {
            prepare();
        }
        if (uvs == null || failed || hole && !deep()) {
            sky(g, width, height);
            return;
        }
        long frame = Motion.frameId();
        if (moved != frame) {
            boolean fresh = frame - wanted > 30;
            wanted = frame;
            moved = frame;
            move(fresh, mouseX / width * 2 - 1, mouseY / height * 2 - 1);
        }
        if (land.pieces.isEmpty() && !hole) {
            sky(g, width, height);
            return;
        }
        RenderTarget main = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        GpuTextureView view = PAINT.prepare(main.width, main.height);
        paint = true;
        g.guiRenderState.addGuiElement(new BlitRenderState(RenderPipelines.GUI_TEXTURED,
                TextureSetup.singleTexture(view, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)),
                new Matrix3x2f(g.pose()), 0, 0, width, height, 0.0f, 1.0f, 1.0f, 0.0f, -1, null));
        float in = Motion.clamp01(shown / 26.0f);
        if (in < 1.0f && !hole) {
            sky(g, width, height, 1.0f - in);
        }
    }

    /** Runs right before the interface is drawn: the world's own render passes. */
    public static void paint() {
        if (!paint) {
            PROPS.clear();
            return;
        }
        paint = false;
        boolean hole = place == Place.HOLE;
        TextureAtlas atlas = hole ? null : Mats.atlas();
        try {
            if (hole && (PROPS.isEmpty() || PROPS.getFirst().texture == null || !deep())) {
                PROPS.clear(); // in the middle of a reload: the last picture stays for a frame
                painted = Motion.frameId();
                return;
            }
            if (hole || atlas != null) {
                PAINT.judge(Motion.dt());
                PAINT.render(VIEW, hole ? null : land, PROPS, atlas, hole);
                painted = Motion.frameId();
            }
        } catch (RuntimeException e) {
            failed = true;
            System.err.println("[atlas] the menu world is switched off: " + e);
            e.printStackTrace();
        }
        PROPS.clear();
    }

    /** Prepares the world while the game is still loading; a little work per frame, the rest on another thread. */
    public static void prepare() {
        if (failed || Atlas.off()) {
            return;
        }
        TextureAtlas atlas = Mats.atlas();
        if (atlas == null) {
            return;
        }
        if (seen != atlas.getTextureView()) {
            seen = atlas.getTextureView();
            Map<String, Grid.Uv> now = read(atlas);
            possible = null;
            if (!now.equals(uvs)) {
                uvs = now;
                generation++;
                if (land != null) {
                    land.close();
                }
                LOADING.clear();
                shown = 0.0f;
                land = new Model(() -> new Land().build(), uvs, 16, 0, 0, 0, true);
                LOADING.add(land);
            }
        }
        if (possible == null) {
            possible = Paint.possible();
            if (!possible) {
                failed = true;
                System.err.println("[atlas] this graphics driver did not accept the menu world; menus use a plain sky");
                return;
            }
        }
        int budget = Model.budget();
        for (int i = 0; i < LOADING.size() && budget > 0; i++) {
            Model m = LOADING.get(i);
            budget = m.upload(budget);
            if (m.ready()) {
                LOADING.remove(i--);
            }
        }
    }

    private static Object seen;

    private static Map<String, Grid.Uv> read(TextureAtlas atlas) {
        Map<String, Grid.Uv> map = new HashMap<>();
        for (Vox v : Vox.ALL) {
            for (String name : new String[]{v.top, v.side, v.bottom}) {
                if (name != null && !map.containsKey(name)) {
                    TextureAtlasSprite s = atlas.getSprite(Identifier.withDefaultNamespace("block/" + name));
                    map.put(name, new Grid.Uv(s.getU0(), s.getV0(), s.getU1(), s.getV1()));
                }
            }
        }
        return map;
    }

    private static float hourNow() {
        if (hour >= 0) {
            return hour;
        }
        LocalTime t = LocalTime.now();
        return t.getHour() + t.getMinute() / 60.0f;
    }

    private static void move(boolean fresh, float mx, float my) {
        float dt = Motion.dt();
        float[] goalLight = Place.light(place.light, hourNow());
        boolean hole = place == Place.HOLE;
        boolean snap = !placed || Motion.reduced() || hole != wasHole;
        wasHole = hole;
        if (light == null) {
            light = goalLight.clone();
        }
        float stiff = 11.0f;
        for (int i = 0; i < 9; i++) {
            float goal = i < 6 ? place.pose[i] + OFFSET[i] : i == 6 ? place.fov : i == 7 ? place.focus : place.blur;
            if (snap) {
                CAM[i] = goal;
                SPEED[i] = 0;
                continue;
            }
            // a critically damped spring in small steps, so that a slow frame cannot throw the camera
            float left = Math.min(dt, 0.1f);
            while (left > 0.0f) {
                float h = Math.min(left, 0.008f);
                float a = stiff * (goal - CAM[i]) - 2.0f * (float) Math.sqrt(stiff) * SPEED[i];
                SPEED[i] += a * h;
                CAM[i] += SPEED[i] * h;
                left -= h;
            }
        }
        boolean led = railed == Motion.frameId();
        if (led) {
            for (int i = 0; i < 9; i++) {
                CAM[i] = FROM[i] + (RAIL[i] - FROM[i]) * grip;
                SPEED[i] = 0;
            }
        }
        for (int i = 0; i < light.length; i++) {
            light[i] = snap ? goalLight[i] : Motion.ease(light[i], goalLight[i], 3.4f);
        }
        placed = true;
        if (land.ready() || shown > 0) {
            // it speeds up as it goes and has to stop: without an end it reaches infinity in minutes, and times a resting clock that is not a number
            shown = Math.min(1000, shown + (Motion.reduced() ? 1000 : dt * (38 + shown * 0.55f)));
        }
        leanX = Motion.ease(leanX, mx, 4.0f);
        leanY = Motion.ease(leanY, my, 4.0f);
        whole = Motion.ease(whole, wholeTo, 7.0f);
        float t = Motion.wave();
        float idle = Motion.idle();
        View v = VIEW;
        v.time = t % 3600.0f;
        v.eye.set(CAM[0], CAM[1], CAM[2]);
        v.forward.set(CAM[3] - CAM[0], CAM[4] - CAM[1], CAM[5] - CAM[2]).normalize();
        v.right.set(-v.forward.z, 0, v.forward.x).normalize();
        float reach = hole || led ? 0 : Math.min(1.0f, CAM[7] / 40.0f);
        float drift = place == Place.FORGE || place == Place.WORLDS || place == Place.SERVERS ? 0 : idle; // where words hang on things, they hang still
        float sx = (leanX * 1.5f + (float) Math.sin(t * 0.21f) * 0.55f * drift) * idle * reach;
        float sy = (-leanY * 0.8f + (float) Math.sin(t * 0.29f + 1.3f) * 0.30f * drift) * idle * reach;
        v.eye.add(v.right.x * sx, sy, v.right.z * sx);
        v.forward.set(CAM[3] - v.eye.x, CAM[4] - v.eye.y, CAM[5] - v.eye.z).normalize();
        v.right.set(-v.forward.z, 0, v.forward.x).normalize();
        // the camera leans into its own turns
        float roll = Math.clamp((SPEED[0] * v.right.x + SPEED[2] * v.right.z) * 0.0035f, -0.10f, 0.10f) * idle
                + (float) Math.sin(t * 0.17f) * 0.004f * drift;
        v.up.set(v.right).cross(v.forward).normalize();
        Vector3f r0 = new Vector3f(v.right);
        v.right.mul((float) Math.cos(roll)).add(v.up.x * (float) Math.sin(roll), v.up.y * (float) Math.sin(roll), v.up.z * (float) Math.sin(roll));
        v.up.mul((float) Math.cos(roll)).sub(r0.mul((float) Math.sin(roll)));

        float rush = (float) Math.sqrt(SPEED[0] * SPEED[0] + SPEED[1] * SPEED[1] + SPEED[2] * SPEED[2]);
        float fov = CAM[6] + Math.min(18.0f, rush * 0.10f) * idle;
        float th = (float) Math.tan(Math.toRadians(fov) * 0.5);
        float aspect = guiWidth / guiHeight;
        float tw = th * aspect;
        if (aspect < 1.5f) { // keep what matters in a narrow window
            tw = th * 1.5f;
            th = tw / aspect;
        }
        v.zeroToOne = RenderSystem.getDevice().getDeviceInfo().isZZeroToOne();
        v.near = 0.08f;
        Matrix4f m = v.viewProj;
        float zw = v.zeroToOne ? 0.0f : -1.0f;
        float zc = v.zeroToOne ? v.near : 2.0f * v.near;
        m.set(v.right.x / tw, v.up.x / th, zw * v.forward.x, v.forward.x,
                v.right.y / tw, v.up.y / th, zw * v.forward.y, v.forward.y,
                v.right.z / tw, v.up.z / th, zw * v.forward.z, v.forward.z,
                0, 0, zc, 0);
        v.right.mul(tw);
        v.up.mul(th);

        float[] l = light;
        v.sunDir.set(l[0], l[1], l[2]).normalize();
        v.sun = l[3];
        v.sunColor.set(l[4], l[5], l[6], 0);
        v.skyTop.set(l[7], l[8], l[9], 0);
        v.skyLow.set(l[10], l[11], l[12], 0);
        v.fog.set(l[13], l[14], l[15], l[16]);
        v.layer.set(l[17], l[18], l[19], 118.0f);
        sun(v);

        // a flight through rock is a flight through the dark
        Grid grid = land.grid;
        boolean buried = !hole && !led && grid != null && grid.solid((int) v.eye.x, (int) v.eye.y, (int) v.eye.z);
        dark = Motion.ease(dark, buried ? 1.0f : darkTo, buried ? 22.0f : 7.0f);
        v.build.set(CAM[3] * 0.4f + CAM[0] * 0.6f, CAM[5] * 0.4f + CAM[2] * 0.6f, shown > 420 ? 1.0e6f : shown, 0);
        if (hole) {
            v.build.set(holeWay, holeLight, 0, 0);
        }
        v.post.set(CAM[7], CAM[8] * 0.35f * (Motion.reduced() ? 0.5f : 1.0f), Math.max(whole, Math.min(0.30f, Math.max(0, rush - 25) * 0.004f)), dark);
        torch(v, hole || led ? null : grid, mx, my, tw, th);

        SCRATCH.set(v.sunDir.x, v.sunDir.y, v.sunDir.z, 0).mul(v.viewProj);
        float rays = SCRATCH.w > 0.05f ? l[21] * Motion.clamp01(SCRATCH.w * 3.0f) : 0.0f;
        float w = Math.max(0.05f, SCRATCH.w);
        v.sunScreen.set(SCRATCH.x / w * 0.5f + 0.5f, SCRATCH.y / w * 0.5f + 0.5f, rays, l[20]);
    }

    private static final Matrix4f SUN = new Matrix4f();
    private static final Vector3f CENTRE = new Vector3f();

    private static void sun(View v) {
        // the shadow map covers what the camera looks at and moves in whole texels, or edges would crawl
        float reach = Math.clamp(CAM[7] * 1.15f, 34.0f, 82.0f);
        CENTRE.set(v.forward).mul(reach * 0.85f).add(v.eye);
        SUN.identity().lookAlong(-v.sunDir.x, -v.sunDir.y, -v.sunDir.z, 0, 1, 0);
        SUN.transformPosition(CENTRE);
        float texel = reach * 2 / 2048.0f;
        float cx = Math.round(CENTRE.x / texel) * texel;
        float cy = Math.round(CENTRE.y / texel) * texel;
        float cz = CENTRE.z;
        float depth = 190.0f;
        // nearer to the sun is larger
        float zs = v.zeroToOne ? 0.5f / depth : 1.0f / depth;
        float zo = v.zeroToOne ? 0.5f : 0.0f;
        v.sunMat.set(1 / reach, 0, 0, 0, 0, 1 / reach, 0, 0, 0, 0, zs, 0, -cx / reach, -cy / reach, -cz * zs + zo, 1).mul(SUN);
    }

    private static void torch(View v, Grid grid, float mx, float my, float tw, float th) {
        if (grid == null) {
            v.torch.set(0, 0, 0, 0);
            return;
        }
        float dx = v.forward.x + v.right.x * mx - v.up.x * my;
        float dy = v.forward.y + v.right.y * mx - v.up.y * my;
        float dz = v.forward.z + v.right.z * mx - v.up.z * my;
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        float[] hit = grid.ray(v.eye.x, v.eye.y, v.eye.z, dx / len, dy / len, dz / len, 130.0f);
        float strength = hit == null ? 0.0f : 1.0f;
        if (hit != null) {
            float back = 1.3f;
            for (int i = 0; i < 3; i++) {
                float d = i == 0 ? dx : i == 1 ? dy : dz;
                TORCH[i] = TORCH[3] < 0.02f ? hit[i + 1] - d / len * back : Motion.ease(TORCH[i], hit[i + 1] - d / len * back, 16.0f);
            }
        }
        TORCH[3] = Motion.ease(TORCH[3], strength, 6.0f);
        v.torch.set(TORCH[0], TORCH[1], TORCH[2], TORCH[3]);
    }

    // ---- without the world -------------------------------------------------------------------------------------------

    /** Whether the menu world was on the screen a moment ago. */
    public static boolean fresh() {
        return Motion.frameId() - painted <= 5;
    }

    /** The last picture of the menu world, cut into blocks; {@code t} from whole to gone. */
    public static void shards(GuiGraphicsExtractor g, float t) {
        GpuTextureView view = PAINT.picture();
        if (view == null) {
            return;
        }
        float w = g.guiWidth();
        float h = g.guiHeight();
        atlas.Mesh m = atlas.Mesh.picture(TextureSetup.singleTexture(view, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)));
        int cols = 20;
        int rows = Math.max(6, Math.round(cols * h / w));
        float sw = w / cols;
        float sh = h / rows;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                float dx = (c + 0.5f) / cols - 0.5f;
                float dy = (r + 0.5f) / rows - 0.5f;
                float late = (float) Math.sqrt(dx * dx + dy * dy) * 0.75f + Motion.hash(r * 57 + c) * 0.16f;
                float k = Motion.clamp01((t - late * 0.75f) / 0.42f);
                if (k >= 1) {
                    continue;
                }
                float e = k * k;
                float size = 1 - e;
                float turn = e * (Motion.hash(c * 91 + r) - 0.5f) * 3.0f;
                float cx = (c + 0.5f) * sw + dx * e * w * 0.22f;
                float cy = (r + 0.5f) * sh + e * h * 0.30f + dy * e * h * 0.1f;
                float co = (float) Math.cos(turn) * size;
                float si = (float) Math.sin(turn) * size;
                float hx = sw * 0.5f + 0.15f;
                float hy = sh * 0.5f + 0.15f;
                float u0 = c / (float) cols;
                float u1 = (c + 1) / (float) cols;
                float v0 = 1 - r / (float) rows;
                float v1 = 1 - (r + 1) / (float) rows;
                int shade = (int) (255 * (1 - e * 0.5f));
                int argb = 0xFF000000 | shade << 16 | shade << 8 | shade;
                m.vertex(cx - hx * co + hy * si, cy - hx * si - hy * co, u0, v0, argb);
                m.vertex(cx - hx * co - hy * si, cy - hx * si + hy * co, u0, v1, argb);
                m.vertex(cx + hx * co - hy * si, cy + hx * si + hy * co, u1, v1, argb);
                m.vertex(cx + hx * co + hy * si, cy + hx * si - hy * co, u1, v0, argb);
            }
        }
        m.draw(g);
    }

    /** The last picture of the menu world with an opening that grows from its middle; {@code t} from whole to gone. */
    public static void iris(GuiGraphicsExtractor g, float t) {
        GpuTextureView view = PAINT.picture();
        if (view == null) {
            return;
        }
        float w = g.guiWidth();
        float h = g.guiHeight();
        float cx = w * 0.5f;
        float cy = h * 0.5f;
        float far = (float) Math.hypot(cx, cy);
        float e = t * t * (1.6f - 0.6f * t);
        float r = e * far * 1.25f;
        float zoom = 1 / (1 + 0.55f * e); // the picture comes nearer as it opens, as if one flew out of it
        float soft = 6 + 0.16f * r;
        atlas.Mesh m = atlas.Mesh.picture(TextureSetup.singleTexture(view, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)));
        atlas.Mesh rim = atlas.Mesh.ink();
        int n = 72;
        float[] rings = {r, r + soft, far * 1.05f + soft};
        for (int i = 0; i < n; i++) {
            double a0 = i * 2 * Math.PI / n;
            double a1 = (i + 1) * 2 * Math.PI / n;
            float c0 = (float) Math.cos(a0);
            float s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1);
            float s1 = (float) Math.sin(a1);
            for (int k = 0; k < 2; k++) {
                float in = rings[k];
                float out = Math.max(rings[k + 1], in);
                int inner = k == 0 ? 0x00FFFFFF : 0xFFFFFFFF;
                iris(m, cx, cy, w, h, zoom, c0, s0, out, -1);
                iris(m, cx, cy, w, h, zoom, c0, s0, in, inner);
                iris(m, cx, cy, w, h, zoom, c1, s1, in, inner);
                iris(m, cx, cy, w, h, zoom, c1, s1, out, -1);
            }
            // light along the edge
            float glow = 1 - Motion.smooth((t - 0.55f) / 0.45f);
            int full = (int) (235 * glow) << 24 | 0xC9A2FF;
            int none = 0x8A3CFF;
            float mid = r + soft * 0.55f;
            float wide = 5 + 0.12f * r;
            rim.quad(cx + c0 * (mid + wide), cy + s0 * (mid + wide), cx + c0 * mid, cy + s0 * mid,
                    cx + c1 * mid, cy + s1 * mid, cx + c1 * (mid + wide), cy + s1 * (mid + wide), none, full, full, none);
            float low = Math.max(0, mid - wide * 0.6f);
            rim.quad(cx + c0 * mid, cy + s0 * mid, cx + c0 * low, cy + s0 * low,
                    cx + c1 * low, cy + s1 * low, cx + c1 * mid, cy + s1 * mid, full, none, none, full);
        }
        m.draw(g);
        rim.draw(g);
    }

    private static void iris(atlas.Mesh m, float cx, float cy, float w, float h, float zoom, float c, float s, float r, int argb) {
        float x = c * r;
        float y = s * r;
        m.vertex(cx + x, cy + y, 0.5f + x / w * zoom, 0.5f - y / h * zoom, argb);
    }

    public static void sky(GuiGraphicsExtractor g, int width, int height) {
        sky(g, width, height, 1.0f);
    }

    /** What stands in for the world before it exists or where the graphics driver cannot draw it. */
    public static void sky(GuiGraphicsExtractor g, int width, int height, float a) {
        atlas.Mesh m = atlas.Mesh.ink();
        int alpha = (int) (a * 255) << 24;
        m.gradient(0, 0, width, height * 0.62f, alpha | 0x10182A, alpha | 0x35405C);
        m.gradient(0, height * 0.62f, width, height, alpha | 0x35405C, alpha | 0x0C0F18);
        float t = Motion.wave();
        for (int layer = 0; layer < 3; layer++) {
            int c = alpha | (layer == 0 ? 0x2A334B : layer == 1 ? 0x1C2336 : 0x10141F);
            float size = 14 + layer * 8;
            float shift = t * (1 + layer) * 1.5f * Motion.idle();
            int first = (int) Math.floor(shift / size);
            for (int i = first; i * size - shift < width; i++) {
                float h = height * (0.30f - layer * 0.08f) * (0.35f + Land.noise(i * 0.23f, layer * 9.0f, 7));
                h = Math.round(h / size * 2) * size / 2;
                m.rect(i * size - shift, height - h, i * size - shift + size + 0.2f, height, c);
            }
        }
        m.draw(g);
    }
}
