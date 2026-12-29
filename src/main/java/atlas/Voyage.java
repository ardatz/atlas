package atlas;

import atlas.stage.Place;
import atlas.stage.Prop;
import atlas.stage.Sets;
import atlas.stage.Stage;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Every wait of the game: towards a world its island is put together, towards a server a portal rushes past. */
public final class Voyage {
    private static String island;
    private static String name = "";
    private static boolean hardcore;
    private static boolean portal;
    private static float built;
    private static float turn;
    private static long seen;

    private Voyage() {
    }

    public static void toWorld(String id, String title, boolean hard) {
        island = id;
        name = title;
        hardcore = hard;
        portal = false;
        built = 0;
    }

    public static void toServer(String title) {
        portal = true;
        name = title;
        built = 0;
    }

    public static void forget() {
        island = null;
        portal = false;
        name = "";
    }

    /**
     * @param progress 0 to 1, or negative when nobody knows
     * @param text     what is happening
     */
    public static void draw(GuiGraphicsExtractor g, int width, int height, float progress, String text, boolean gate) {
        boolean portal = Voyage.portal || gate;
        long f = Motion.frameId();
        if (f - seen > 30) {
            built = 0;
        }
        boolean step = f != seen;
        seen = f;
        float dt = step ? Motion.dt() : 0;
        turn += Motion.none() ? 0 : dt * 0.5f;
        float goal = progress < 0 ? Math.min(0.85f, built + dt * 0.35f) : Math.max(0.06f, progress);
        built = progress < 0 ? goal : Motion.ease(built, goal, 5);
        Stage.veil(0, 0);
        if (portal) {
            Stage.go(Place.PASSAGE);
            for (int i = 0; i < 7; i++) {
                float z = ((i * 6.0f + Motion.wave() * 9.0f) % 42.0f) - 8.0f;
                float s = 1.0f + 0.05f * (float) Math.sin(Motion.wave() * 2 + i);
                Sets.portal(140, 30.5f, z + 2, (float) Math.sin(i * 1.7f) * 0.12f, s, 0, 0.3f, 1, 1, 1, Motion.clamp01((z + 8) / 9.0f));
            }
            Sets.portal(140, 31.0f, 4, 0, 1.6f, 1, 1.0f + built, 0.9f, 0.8f, 1.2f, 1);
            for (int i = 0; i < 26; i++) {
                float a = i * 2.39996f;
                float z = ((i * 1.9f + Motion.wave() * 16.0f) % 34.0f) + 2;
                float r = 2.4f + (i % 5) * 0.7f;
                Sets.block(i % 3 == 0 ? "CRYING" : "AMETHYST", 140 + (float) Math.cos(a) * r, 35.4f + (float) Math.sin(a) * r * 0.7f, z, 0.22f,
                        Motion.wave() * 2 + i, i, 0.9f);
            }
        } else {
            Stage.go(Place.WORLDS, 0, -3.5f, -10, 0, 2.2f, 4);
            Sets.clouds(88, 172, 80);
            Prop p = Sets.island(island == null ? "atlas" : island, hardcore);
            if (p != null) {
                p.build = Motion.none() ? 1 : built;
                p.matrix.translation(88, 171.0f + (float) Math.sin(Motion.wave() * 0.8f) * 0.3f, 84).rotateY(turn);
                p.tint.set(1, 1, 1, 0);
                Stage.add(p);
            }
        }
        Stage.show(g, width, height, Slab.mouseX(), Slab.mouseY());
        words(g, width, height, progress, text);
    }

    /** The name, what is happening, and a row of blocks that fills up. */
    public static void words(GuiGraphicsExtractor g, int width, int height, float progress, String text) {
        Mesh m = Mesh.ink();
        m.gradient(0, height - 110, width, height, 0x0005070C, 0xD005070C);
        m.draw(g);
        float cx = width * 0.5f;
        if (!name.isEmpty()) {
            float s = Math.min(2.4f, width * 0.8f / Math.max(1, Type.heavyWidth(name, 1)));
            Type.heavy(g, name, cx, height - 74, s, Paints.TEXT, 0.5f);
        }
        if (text != null && !text.isEmpty()) {
            Type.draw(g, text, cx, height - 48, 1.0f, Paints.SOFT, 0.5f);
        }
        row(g, cx, height - 24, Math.min(260, width - 40), progress);
    }

    public static void row(GuiGraphicsExtractor g, float cx, float y, float w, float progress) {
        int n = 20;
        float step = w / n;
        Mesh m = Mesh.stone();
        var off = Mats.PANEL.sprite();
        var on = Mats.GLOW.sprite();
        if (off == null) {
            Mesh i = Mesh.ink();
            i.rect(cx - w / 2, y - 2, cx + w / 2, y + 2, 0x60FFFFFF);
            float p = progress < 0 ? 0.5f + 0.5f * (float) Math.sin(Motion.wave() * 2) : progress;
            i.rect(cx - w / 2, y - 2, cx - w / 2 + w * p, y + 2, Paints.WARM);
            i.draw(g);
            return;
        }
        for (int i = 0; i < n; i++) {
            float at = (i + 0.5f) / n;
            float lit;
            if (progress < 0) {
                float d = Math.abs(((Motion.wave() * 0.6f) % 1.4f) - 0.2f - at);
                lit = Motion.clamp01(1 - d * 6);
            } else {
                lit = Motion.clamp01((progress - at) * n + 0.5f);
                lit = Motion.none() ? Math.round(lit) : lit;
            }
            float x = cx - w / 2 + (i + 0.5f) * step;
            float size = step * (0.52f + lit * 0.10f);
            float hop = progress < 0 ? lit * 3 : lit * (1 - lit) * 16;
            var s = lit > 0.5f ? on : off;
            Slab.cube(m, s, s, lit > 0.5f ? -1 : Mats.PANEL.tint, lit > 0.5f ? -1 : Mats.PANEL.tint, x, y - hop, size, size,
                    0.785f + lit * 1.57f, 0.5f, 0.6f + lit * 0.7f);
        }
        m.draw(g);
    }
}
