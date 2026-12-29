package atlas;

import atlas.stage.Stage;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** The very first seconds, when neither fonts nor textures exist: the name is laid block by block as loading goes on. */
public final class Intro {
    private static final String[] ROWS = {
            ".##..####.#....##...###", "#..#..#...#...#..#.#...", "#..#..#...#...#..#.#...", "####..#...#...####..##.",
            "#..#..#...#...#..#....#", "#..#..#...#...#..#....#", "#..#..#...###.#..#.###."};
    private static float shown;
    private static long seen = -100;
    private static int even;
    private static long before;
    private static long first;

    private Intro() {
    }

    /** 0 for the very first frames of the game, which never come evenly: the name starts to build when they do. */
    public static float flow() {
        if (even >= 5) {
            return 1;
        }
        long now = System.nanoTime();
        even = now - before < 34_000_000L || before != 0 && now - first > 700_000_000L ? even + 1 : 0;
        if (first == 0) {
            first = now;
        }
        before = now;
        return 0;
    }

    public static void draw(GuiGraphicsExtractor g, float progress, float alpha) {
        int w = g.guiWidth();
        int h = g.guiHeight();
        long f = Motion.frameId();
        if (f - seen > 20) {
            shown = 0;
        }
        if (f != seen) {
            shown = Motion.ease(shown, progress, 4);
        }
        seen = f;
        Stage.sky(g, w, h, alpha);
        int cols = ROWS[0].length();
        int rows = ROWS.length;
        float s = Math.min(w * 0.62f / cols, h * 0.34f / rows);
        float x0 = (w - cols * s) * 0.5f;
        float y0 = h * 0.30f;
        float time = Motion.wave();
        Mesh m = Mesh.ink();
        int total = 0;
        for (String r : ROWS) {
            for (int i = 0; i < cols; i++) {
                total += r.charAt(i) == '#' ? 1 : 0;
            }
        }
        int laid = 0;
        for (int r = rows - 1; r >= 0; r--) { // from the ground up
            for (int c = 0; c < cols; c++) {
                if (ROWS[r].charAt(c) != '#') {
                    continue;
                }
                float t = Motion.clamp01((shown * 1.06f - laid / (float) total) * total / 9.0f);
                t = Motion.none() && t > 0 ? 1 : t;
                laid++;
                float x = x0 + c * s;
                float y = y0 + r * s;
                if (t < 1) {
                    m.rect(x + s * 0.42f, y + s * 0.42f, x + s * 0.58f, y + s * 0.58f, Slab.alpha(0x30FFFFFF, alpha));
                }
                if (t <= 0) {
                    continue;
                }
                float drop = (1 - Motion.outBack(t)) * -s * 5;
                float a = alpha * Motion.clamp01(t * 3);
                y += drop + (float) Math.sin(time * 1.6f + c * 0.35f) * s * 0.05f;
                float d = s * 0.22f;
                float n = Motion.hash(c * 13 + r * 71) * 0.14f;
                boolean lid = r == 0 || ROWS[r - 1].charAt(c) != '#';
                float sweep = Math.max(0, 1 - Math.abs(((time * 0.55f) % 1.6f) * cols - c - r) * 0.22f);
                int front = Slab.mix(Slab.mix(0xFFE9E4DA, 0xFFB9B3A8, n * 4 + r * 0.05f), 0xFFFFE9B0, sweep * 0.8f);
                m.quad(x + s, y, x + s, y + s, x + s + d, y + s - d, x + s + d, y - d, Slab.alpha(0xFF8A5A38, a));
                m.quad(x + d, y - d, x, y, x + s, y, x + s + d, y - d, Slab.alpha(lid ? 0xFF7DB84C : 0xFFF6F3EC, a));
                m.gradient(x, y, x + s, y + s, Slab.alpha(front, a), Slab.alpha(Slab.mix(front, 0xFF6A6560, 0.16f), a));
                m.rect(x, y, x + s, y + s * 0.06f, Slab.alpha(0x60FFFFFF, a));
                if (lid) {
                    m.rect(x, y, x + s, y + s * (0.18f + n), Slab.alpha(0xFF6CA63F, a));
                    m.rect(x + s * 0.2f, y + s * 0.1f, x + s * 0.4f, y + s * 0.34f, Slab.alpha(0xFF6CA63F, a));
                    m.rect(x + s * 0.7f, y + s * 0.1f, x + s * 0.84f, y + s * 0.27f, Slab.alpha(0xFF6CA63F, a));
                }
            }
        }
        // the ground below fills with light
        float bw = cols * s;
        float by = y0 + rows * s + s * 1.7f;
        int n = cols;
        for (int i = 0; i < n; i++) {
            float lit = Motion.clamp01(shown * n - i);
            lit = Motion.none() ? Math.round(lit) : lit;
            float bx = x0 + i * s;
            float up = lit * (1 - lit) * s * 2;
            m.rect(bx + s * 0.1f, by - up, bx + s * 0.9f, by + s * 0.36f - up, Slab.alpha(Slab.mix(0xFF2A3044, 0xFFFFC65A, lit), alpha));
            m.rect(bx + s * 0.1f, by + s * 0.28f - up, bx + s * 0.9f, by + s * 0.36f - up, Slab.alpha(0x50000000, alpha));
        }
        m.glow(x0 + bw * Motion.clamp01(shown), by + s * 0.2f, s * 2.4f, Slab.alpha(0x70FFB040, alpha));
        m.draw(g);
    }
}
