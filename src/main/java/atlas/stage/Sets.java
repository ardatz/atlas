package atlas.stage;

import atlas.Motion;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** The moving things of the menu world: the name, the portals, the islands, the pistons, the player by the fire. */
public final class Sets {
    private static int generation = -1;
    private static final Prop[] NAME = new Prop[5];
    private static final float[] DROP = new float[5];
    private static Prop portal;
    private static Prop surface;
    private static Prop stairs;
    private static final Prop[] CLOUDS = new Prop[5];
    private static final Map<String, Prop> ISLANDS = new HashMap<>();
    private static final Map<String, Long> USED = new HashMap<>();
    private static final Map<Vox, Prop> BLOCKS = new HashMap<>();

    private Sets() {
    }

    private static boolean check() {
        if (!Stage.ready()) {
            return false;
        }
        if (generation != Stage.generation()) {
            generation = Stage.generation();
            java.util.Arrays.fill(NAME, null);
            java.util.Arrays.fill(CLOUDS, null);
            portal = null;
            stairs = null;
            surface = null;
            ISLANDS.clear();
            BLOCKS.clear();
        }
        return true;
    }

    /** Has everything the menus will need built before they need it. */
    public static void prewarm() {
        if (!check()) {
            return;
        }
        if (NAME[0] == null) {
            for (int i = 0; i < 5; i++) {
                int n = i;
                NAME[i] = Stage.prop(() -> Land.letter(n), 4, 1, 2.5f);
                CLOUDS[i] = Stage.prop(() -> Land.cloud(n), 13, 1, 8);
                CLOUDS[i].shadow = false;
            }
        }
        if (portal == null) {
            portal = Stage.prop(Land::portal, 4, 0, 2.5f);
            surface = Stage.prop(Land::portalSurface, 3, 0, 1.5f);
            stairs = Stage.prop(Land::stairs, 7, 11, 1);
        }
    }

    /** The five letters on their shelf of rock. They fall into place one by one and lift when the pointer is near. */
    public static void name(float mouseX, float mouseY) {
        prewarm();
        if (NAME[0] == null) {
            return;
        }
        float in = Stage.arrived();
        float[] at = POINT;
        for (int i = 0; i < 5; i++) {
            Prop p = NAME[i];
            float x = 100 + (i - 2) * 10.2f;
            float near = 0;
            if (Stage.project(x, 39, 72, at)) {
                float d = (float) Math.hypot(at[0] - mouseX, at[1] - mouseY);
                near = Motion.clamp01(1.0f - d / 60.0f);
            }
            DROP[i] = Motion.ease(DROP[i], near, 7.0f);
            float t = Motion.clamp01(in * 2.4f - 0.45f - i * 0.16f);
            p.build = t;
            float bob = (float) Math.sin(Motion.wave() * 1.1f + i * 0.9f) * 0.12f * Motion.idle();
            p.matrix.translation(x, 33.0f + DROP[i] * 1.6f + bob * DROP[i] + (1 - t) * 14, 72.0f)
                    .rotateY((float) Math.sin(Motion.wave() * 0.9f + i) * 0.10f * DROP[i]).scale(1.38f);
            p.tint.set(1, 1, 1, DROP[i] * 0.16f);
            Stage.add(p);
        }
    }

    /** The player on the log by the fire; the head follows the pointer. */
    public static void player(float mouseX, float mouseY) {
        if (check() && Stage.landed()) {
            block("OAK_LOG", 98.6f, Stage.ground(98, 131) + 1.27f, 131.5f, 0.55f, -1.75f, 0, 0);
            Guy.draw(98.5f, Stage.ground(98, 131) + 1.0f, 131.5f, -1.75f, mouseX, mouseY);
        }
    }

    /** Clouds the islands float over. */
    public static void clouds(float cx, float cy, float cz) {
        prewarm();
        for (int i = 0; i < 14; i++) {
            Prop base = CLOUDS[i % 5];
            if (base == null) {
                return;
            }
            Prop p = new Prop(base.model);
            p.shadow = false;
            float span = 190;
            float x = ((i * 47.0f + Motion.wave() * (0.7f + i % 3 * 0.35f)) % span + span) % span - span / 2;
            p.matrix.translation(cx + x, cy - 13 - (i * 7 % 9), cz + 26 - i * 9.0f).scale(1.6f + i % 3 * 0.6f);
            Stage.add(p);
        }
    }

    private static final float[] POINT = new float[3];

    /** One portal. {@code open} lights it, {@code hue} tells how good the connection is: 0 none, 1 perfect. */
    public static void portal(float x, float y, float z, float turn, float scale, float open, float hover, float r, float g,
                              float b, float build) {
        prewarm();
        if (portal == null) {
            return;
        }
        Prop frame = new Prop(portal.model);
        frame.build = build;
        frame.matrix.translation(x, y, z).rotateY(turn).scale(scale);
        frame.tint.set(1, 1, 1, hover * 0.35f);
        Stage.add(frame);
        if (open > 0.01f) {
            Prop s = new Prop(surface.model);
            s.shadow = false;
            float pulse = 0.9f + 0.1f * (float) Math.sin(Motion.wave() * 3 + x);
            s.matrix.translation(x, y + scale, z).rotateY(turn).scale(scale, scale * open, scale * 0.3f);
            s.tint.set(r, g, b, (0.6f + hover * 1.4f) * pulse);
            Stage.add(s);
        }
    }

    /** Height and depth of a step of the stairs to a portal. */
    private static final float RISE = 0.47f;
    private static final float TREAD = RISE * 2;

    /** Stairs that lead up to a sill, coming down from it towards the camera; they rise out of the ground in one piece. */
    public static void stairs(float x, float top, float z, float build) {
        prewarm();
        if (stairs != null) {
            stairs.build = 1;
            stairs.matrix.translation(x, top - (1 - build) * 10.5f * RISE, z).scale(RISE);
            Stage.add(stairs);
        }
    }

    /** How high one stands on those stairs, already lifting for the next step. */
    public static float step(float top, float z, float at) {
        float n = Math.clamp((at - z) / TREAD, 0.0f, 10.0f);
        int i = (int) n;
        return i == 0 ? top : top - RISE * (i - (1 - Motion.smooth((n - i) / 0.4f)));
    }

    /** The player on their feet, seen from behind, walking away. */
    public static void walk(float x, float y, float z, float phase, float size) {
        Guy.walk(x, y, z, phase, size);
    }

    /** The player gliding through a portal, seen from behind. */
    public static void glide(float x, float y, float z, float lean) {
        Guy.glide(x, y, z, lean);
    }

    /** The island a world lives on, or null while it is being made. */
    public static Prop island(String id, boolean hardcore) {
        if (!check()) {
            return null;
        }
        USED.put(id, Motion.frameId());
        Prop p = ISLANDS.get(id);
        if (p == null) {
            long seed = id.hashCode() * 0x9E3779B97F4A7C15L;
            p = Stage.prop(() -> Land.island(seed, hardcore), 9.5f, 11, 9.5f);
            p.build = 0.0f;
            ISLANDS.put(id, p);
            if (ISLANDS.size() > 40) {
                for (Iterator<Map.Entry<String, Prop>> it = ISLANDS.entrySet().iterator(); it.hasNext(); ) {
                    Map.Entry<String, Prop> e = it.next();
                    if (Motion.frameId() - USED.getOrDefault(e.getKey(), 0L) > 200) {
                        Stage.drop(e.getValue());
                        it.remove();
                    }
                }
            }
        }
        return p;
    }

    /** A single block, for pistons and debris. */
    public static void block(String name, float x, float y, float z, float scale, float turn, float tilt, float glow) {
        if (!check()) {
            return;
        }
        Vox v = Vox.valueOf(name);
        Prop base = BLOCKS.computeIfAbsent(v, k -> Stage.prop(() -> Land.single(k), 1.5f, 1.5f, 1.5f));
        if (!base.ready()) {
            return;
        }
        Prop p = new Prop(base.model);
        p.matrix.translation(x, y, z).rotateY(turn).rotateX(tilt).scale(scale);
        p.tint.set(1, 1, 1, glow);
        Stage.add(p);
    }

    static Matrix4f matrix(Prop p) {
        return p.matrix;
    }
}
