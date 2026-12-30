package atlas;

import atlas.stage.Place;
import atlas.stage.Sets;
import atlas.stage.Stage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * The way to a server. You walk up to the portal and through it, the view dives in after you, and both glide through
 * the hole behind it for as long as the connection takes. It only ever shows what happens: nothing waits for it, and
 * wherever it is when the world is there, the world opens.
 */
public final class Journey {
    /** You are gone, then the view reaches the portal. */
    private static final float GONE = 1.75f;
    private static final float DIVE = 2.35f;
    /** Where the portal of the chosen server stands on the terrace, and how large. */
    private static final float X = 140;
    private static final float FLOOR = 34;
    private static final float Z = 31;
    private static final float SCALE = 1.34f;
    private static final float SILL = FLOOR + 2 * SCALE;

    private static float t;
    private static float way;
    private static long last;
    private static long frame = -100;

    private Journey() {
    }

    /** From the terrace. */
    public static void begin() {
        t = 0;
        way = 0;
        last = 0;
    }

    /** Straight into the hole, for a portal inside a world. */
    private static void inside() {
        t = DIVE + 0.5f;
        way = 0;
        last = 0;
    }

    /** Draws where the two are now. */
    public static void scene(GuiGraphicsExtractor g, int width, int height, boolean gate) {
        long f = Motion.frameId();
        if (gate && f - frame > 20) {
            inside();
        }
        if (f != frame) {
            long now = System.nanoTime();
            // by the clock, so that it is as quick at 30 frames as at 300; a long frame is not made up for
            float step = last == 0 ? 0 : Math.min(0.1f, (now - last) / 1.0e9f) * Curtain.flow();
            last = now;
            t += step;
            if (t > DIVE && !Motion.reduced()) {
                way += step * (22 + 26 * (float) Math.exp(-(t - DIVE) * 1.6f));
            }
        }
        frame = f;
        Stage.veil(0, 0);
        if (Motion.reduced() || !Stage.deep()) {
            hole(g, width, height, 9);
        } else if (t < DIVE) {
            walk(g, width, height);
        } else {
            hole(g, width, height, t - DIVE);
        }
    }

    private static void walk(GuiGraphicsExtractor g, int width, int height) {
        float k = Motion.clamp01(t / DIVE);
        // follows close behind, and is still moving when it gets there
        float come = Motion.smooth(t / 0.95f);
        float eye = 62 - 16.5f * come - (62 - 16.5f - Z) * k * k * k;
        float rise = Motion.smooth(k);
        Stage.go(Place.SERVERS);
        Stage.rail(Motion.smooth(t / 0.7f), X, 38.0f + (SILL + 2.4f - 38.0f) * rise, eye,
                X, 38.5f + (33.6f - 38.5f) * come + (SILL + 2.2f - 33.6f) * k * k * k, eye - 14, 48 + 18 * k * k, Math.max(3, eye - Z + 2), 0.35f);
        Sets.portal(X, FLOOR, Z, 0, SCALE, 1, 0.35f + 0.5f * k, 0.72f, 0.62f, 1.05f, 1);
        Sets.stairs(X, SILL, Z + 0.8f, Motion.outCubic(t / 0.5f));
        float a = Motion.clamp01(t / GONE);
        float z = 40.6f + (Z - 0.8f - 40.6f) * a;
        if (a < 1) {
            float in = Motion.clamp01((t - 0.10f) / 0.35f);
            if (in > 0) {
                Sets.walk(X, Sets.step(SILL, Z + 0.8f, z) + (1 - in) * (1 - in) * 2.2f, z, t * 9.2f, Motion.clamp01(in * 2));
            }
        }
        Stage.show(g, width, height, width * 0.5f, height * 0.5f);
        purple(g, width, height, Motion.smooth((t - DIVE + 0.42f) / 0.42f));
    }

    private static void hole(GuiGraphicsExtractor g, int width, int height, float since) {
        float in = Motion.outCubic(since / 1.5f);
        float w = Motion.wave();
        float idle = Motion.idle();
        Stage.go(Place.HOLE);
        Stage.hole(way, 0.55f * (1 - Curtain.flow()));
        float x = 0.34f * (float) Math.sin(w * 0.55f) * idle;
        float y = 0.20f * (float) Math.sin(w * 0.80f + 1) * idle;
        Sets.glide(x, y - 0.95f, -(9.5f - 5.2f * in), 0.16f * (float) Math.sin(w * 0.55f + 1.2f) * idle);
        Stage.show(g, width, height, width * 0.5f, height * 0.5f);
        purple(g, width, height, 1 - Motion.smooth(since / 0.55f));
    }

    /** The shimmer of a portal over the whole picture. It only gets denser and thinner; the picture behind stays still. */
    public static void purple(GuiGraphicsExtractor g, float width, float height, float a) {
        if (a <= 0.004f) {
            return;
        }
        var s = Pump.bare() ? null : Mats.PORTAL.sprite();
        if (s != null) {
            Mesh m = Mesh.stone();
            int c = (int) (255 * Motion.clamp01(a)) << 24 | 0xE6D8FF;
            m.vertex(0, 0, s.getU0(), s.getV0(), c);
            m.vertex(0, height, s.getU0(), s.getV1(), c);
            m.vertex(width, height, s.getU1(), s.getV1(), c);
            m.vertex(width, 0, s.getU1(), s.getV0(), c);
            m.draw(g);
        }
        Mesh i = Mesh.ink();
        i.rect(0, 0, width, height, (int) (150 * Motion.clamp01(a)) << 24 | 0x7A2BE0);
        i.draw(g);
    }

    /** Whether the way there is what the screen shows, so that a reload in the middle of it does not cut it. */
    public static boolean travelling() {
        return Voyage.portal() && Minecraft.getInstance().level == null && Motion.frameId() - frame < 20;
    }
}
