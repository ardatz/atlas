package atlas;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.FilterMode;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import org.joml.Matrix3x2f;

import java.util.ArrayList;
import java.util.List;

/**
 * Many quads of any shape handed to the game as one element. Meshes live in a ring that is reused three frames later,
 * so drawing with them allocates next to nothing.
 */
public final class Mesh implements GuiElementRenderState {
    private static final int VERTEX = 5;
    @SuppressWarnings("unchecked")
    private static final List<Mesh>[] RING = new List[]{new ArrayList<Mesh>(), new ArrayList<Mesh>(), new ArrayList<Mesh>()};
    private static final int[] USED = new int[3];
    private static int slot;
    private static TextureSetup blocks;
    private static Object blocksView;

    private int[] data = new int[VERTEX * 4 * 32];
    private int size;
    private boolean textured;
    private TextureSetup own;
    private final Matrix3x2f pose = new Matrix3x2f();
    private ScreenRectangle scissor;
    private ScreenRectangle bounds;
    private float minX;
    private float minY;
    private float maxX;
    private float maxY;

    private Mesh() {
    }

    static void recycle() {
        slot = (slot + 1) % 3;
        USED[slot] = 0;
    }

    private static Mesh take(boolean textured) {
        List<Mesh> pool = RING[slot];
        int n = USED[slot]++;
        if (n == pool.size()) {
            pool.add(new Mesh());
        }
        Mesh m = pool.get(n);
        m.size = 0;
        m.textured = textured;
        m.own = null;
        m.minX = m.minY = Float.MAX_VALUE;
        m.maxX = m.maxY = -Float.MAX_VALUE;
        return m;
    }

    /** Plain coloured quads. */
    public static Mesh ink() {
        return take(false);
    }

    /** Quads cut from the game's own block textures. */
    public static Mesh stone() {
        return take(true);
    }

    /** Quads of any other picture. */
    public static Mesh picture(TextureSetup texture) {
        Mesh m = take(true);
        m.own = texture;
        return m;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public void vertex(float x, float y, float u, float v, int argb) {
        if (size + VERTEX > data.length) {
            data = java.util.Arrays.copyOf(data, data.length * 2);
        }
        int i = size;
        data[i] = Float.floatToRawIntBits(x);
        data[i + 1] = Float.floatToRawIntBits(y);
        data[i + 2] = Float.floatToRawIntBits(u);
        data[i + 3] = Float.floatToRawIntBits(v);
        data[i + 4] = argb;
        size = i + VERTEX;
        if (x < minX) minX = x;
        if (y < minY) minY = y;
        if (x > maxX) maxX = x;
        if (y > maxY) maxY = y;
    }

    /** Corners go top left, bottom left, bottom right, top right. */
    public void quad(float ax, float ay, float bx, float by, float cx, float cy, float dx, float dy, int argb) {
        quad(ax, ay, bx, by, cx, cy, dx, dy, argb, argb, argb, argb);
    }

    public void quad(float ax, float ay, float bx, float by, float cx, float cy, float dx, float dy,
                     int a, int b, int c, int d) {
        // back faces are culled, so a quad that came out mirrored is wound the other way round
        if ((bx - ax) * (cy - ay) - (by - ay) * (cx - ax) + (cx - ax) * (dy - ay) - (cy - ay) * (dx - ax) > 0.0f) {
            vertex(ax, ay, 0, 0, a);
            vertex(dx, dy, 0, 0, d);
            vertex(cx, cy, 0, 0, c);
            vertex(bx, by, 0, 0, b);
            return;
        }
        vertex(ax, ay, 0, 0, a);
        vertex(bx, by, 0, 0, b);
        vertex(cx, cy, 0, 0, c);
        vertex(dx, dy, 0, 0, d);
    }

    public void rect(float x0, float y0, float x1, float y1, int argb) {
        quad(x0, y0, x0, y1, x1, y1, x1, y0, argb);
    }

    public void gradient(float x0, float y0, float x1, float y1, int top, int bottom) {
        quad(x0, y0, x0, y1, x1, y1, x1, y0, top, bottom, bottom, top);
    }

    public void across(float x0, float y0, float x1, float y1, int left, int right) {
        quad(x0, y0, x0, y1, x1, y1, x1, y0, left, left, right, right);
    }

    /** A shade without an edge anywhere: full in the middle, gone at the border. */
    public void soft(float x0, float y0, float x1, float y1, float fadeX, float fadeY, int argb) {
        int steps = 4;
        float[] xs = new float[steps * 2 + 2];
        float[] ys = new float[steps * 2 + 2];
        for (int i = 0; i <= steps; i++) {
            float t = i / (float) steps;
            xs[i] = x0 + fadeX * t;
            xs[steps * 2 + 1 - i] = x1 - fadeX * t;
            ys[i] = y0 + fadeY * t;
            ys[steps * 2 + 1 - i] = y1 - fadeY * t;
        }
        int n = xs.length;
        float full = argb >>> 24;
        int[] c = new int[n * n];
        for (int j = 0; j < n; j++) {
            for (int i = 0; i < n; i++) {
                float a = Motion.smooth(Math.min(i, n - 1 - i) / (float) steps) * Motion.smooth(Math.min(j, n - 1 - j) / (float) steps);
                c[j * n + i] = Math.round(full * a) << 24 | argb & 0xFFFFFF;
            }
        }
        for (int j = 0; j + 1 < n; j++) {
            for (int i = 0; i + 1 < n; i++) {
                int k = j * n + i;
                if ((c[k] | c[k + 1] | c[k + n] | c[k + n + 1]) >>> 24 != 0) {
                    quad(xs[i], ys[j], xs[i], ys[j + 1], xs[i + 1], ys[j + 1], xs[i + 1], ys[j], c[k], c[k + n], c[k + n + 1], c[k + 1]);
                }
            }
        }
    }

    /** A line of the given width whose edges fade over half a pixel. */
    public void line(float x0, float y0, float x1, float y1, float w, int argb) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 1.0e-4f) {
            return;
        }
        float nx = -dy / len * w * 0.5f;
        float ny = dx / len * w * 0.5f;
        quad(x0 - nx, y0 - ny, x0 + nx, y0 + ny, x1 + nx, y1 + ny, x1 - nx, y1 - ny, argb);
    }

    /** A soft round glow. */
    public void glow(float cx, float cy, float r, int argb) {
        int clear = argb & 0xFFFFFF;
        float px = cx + r;
        float py = cy;
        for (int i = 1; i <= 16; i++) {
            double a = i * Math.PI / 8.0;
            float x = cx + (float) Math.cos(a) * r;
            float y = cy + (float) Math.sin(a) * r;
            quad(cx, cy, px, py, x, y, cx, cy, argb, clear, clear, argb);
            px = x;
            py = y;
        }
    }

    /** Part of a ring; angles in turns, clockwise from the top. */
    public void arc(float cx, float cy, float r0, float r1, float from, float to, int argb) {
        int steps = Math.max(2, (int) (Math.abs(to - from) * 48));
        float pa = from;
        for (int i = 1; i <= steps; i++) {
            float a = from + (to - from) * i / steps;
            float s0 = (float) Math.sin(pa * 2 * Math.PI);
            float c0 = -(float) Math.cos(pa * 2 * Math.PI);
            float s1 = (float) Math.sin(a * 2 * Math.PI);
            float c1 = -(float) Math.cos(a * 2 * Math.PI);
            quad(cx + s0 * r1, cy + c0 * r1, cx + s0 * r0, cy + c0 * r0, cx + s1 * r0, cy + c1 * r0,
                    cx + s1 * r1, cy + c1 * r1, argb);
            pa = a;
        }
    }

    private static TextureSetup blockTexture() {
        TextureAtlas atlas = Mats.atlas();
        if (atlas == null) {
            return null;
        }
        Object view = atlas.getTextureView();
        if (view != blocksView) {
            blocksView = view;
            blocks = TextureSetup.singleTexture(atlas.getTextureView(),
                    RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
        }
        return blocks;
    }

    public void draw(GuiGraphicsExtractor g) {
        if (size == 0 || textured && own == null && blockTexture() == null) {
            return;
        }
        pose.set(g.pose());
        scissor = g.scissorStack.peek();
        int x = (int) Math.floor(minX);
        int y = (int) Math.floor(minY);
        ScreenRectangle area = new ScreenRectangle(x, y, (int) Math.ceil(maxX) - x, (int) Math.ceil(maxY) - y)
                .transformMaxBounds(pose);
        bounds = scissor == null ? area : scissor.intersection(area);
        if (bounds != null) {
            g.guiRenderState.addGuiElement(this);
        }
    }

    @Override
    public void buildVertices(VertexConsumer out) {
        int[] d = data;
        for (int i = 0; i < size; i += VERTEX) {
            VertexConsumer v = out.addVertexWith2DPose(pose, Float.intBitsToFloat(d[i]), Float.intBitsToFloat(d[i + 1]));
            if (textured) {
                v.setUv(Float.intBitsToFloat(d[i + 2]), Float.intBitsToFloat(d[i + 3]));
            }
            v.setColor(d[i + 4]);
        }
    }

    @Override
    public RenderPipeline pipeline() {
        return textured ? RenderPipelines.GUI_TEXTURED : RenderPipelines.GUI;
    }

    @Override
    public TextureSetup textureSetup() {
        return own != null ? own : textured ? blocks : TextureSetup.noTexture();
    }

    @Override
    public ScreenRectangle scissorArea() {
        return scissor;
    }

    @Override
    public ScreenRectangle bounds() {
        return bounds;
    }
}
