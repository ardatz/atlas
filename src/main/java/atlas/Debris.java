package atlas;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

/**
 * What a closed screen leaves behind: its blocks break up, fall and shrink away on top of whatever comes next, so
 * leaving is animated without ever making anyone wait.
 */
public final class Debris {
    private static final int MAX = 340;
    private static final float LIFE = 0.55f;

    private static final float[][] SEEN = new float[96][5];
    private static final Mats[] SEEN_MAT = new Mats[96];
    private static int count;
    private static long frame;
    private static float scale = 1.0f;

    private static final float[][] BITS = new float[MAX][8];
    private static final Mats[] BIT_MAT = new Mats[MAX];
    private static int next;
    private static float until;
    /** Real time of the newest bit, and how long after it nothing may be left, however slowly frames come. */
    private static long thrown;
    private static final long LIMIT = 1_500_000_000L;
    private static float quiet;

    private Debris() {
    }

    /** A slab tells that it is on the screen. */
    static void seen(GuiGraphicsExtractor g, Mats mat, float x, float y, float w, float h, float shade) {
        long now = Motion.frameId();
        if (now != frame) {
            frame = now;
            count = 0;
        }
        if (count < SEEN.length && Motion.time() > quiet) {
            org.joml.Matrix3x2f p = g.pose();
            float[] s = SEEN[count];
            s[0] = p.m00() * x + p.m10() * y + p.m20();
            s[1] = p.m01() * x + p.m11() * y + p.m21();
            s[2] = w * p.m00();
            s[3] = h * p.m11();
            s[4] = shade;
            SEEN_MAT[count++] = mat;
        }
    }

    /** Whatever still falls is gone at once. */
    static void clear() {
        count = 0;
        until = 0;
    }

    /** The screen that drew the last frame is gone. */
    public static void shatter() {
        if (Motion.reduced() || count == 0 || Motion.frameId() - frame > 3) {
            count = 0;
            return;
        }
        float budget = 220;
        float area = 1;
        for (int i = 0; i < count; i++) {
            area += SEEN[i][2] * SEEN[i][3];
        }
        float size = Math.max(9.0f, (float) Math.sqrt(area / budget));
        for (int i = 0; i < count; i++) {
            float[] s = SEEN[i];
            for (float y = 0; y < s[3] - 2; y += size) {
                for (float x = 0; x < s[2] - 2; x += size) {
                    float r = (float) Math.random();
                    if (r < 0.22f) {
                        continue;
                    }
                    float cx = s[0] + x + size * 0.5f;
                    float cy = s[1] + y + size * 0.5f;
                    bit(SEEN_MAT[i], cx, cy, size * (0.55f + r * 0.4f), (cx - Slab.mouseX()) * 0.35f + (r - 0.6f) * 90,
                            -40 - r * 90, s[4], r * 0.10f);
                }
            }
        }
        count = 0;
    }

    public static void bit(Mats mat, float x, float y, float size, float vx, float vy, float shade, float delay) {
        float[] b = BITS[next];
        BIT_MAT[next] = mat;
        next = (next + 1) % MAX;
        b[0] = x;
        b[1] = y;
        b[2] = vx;
        b[3] = vy;
        b[4] = size;
        b[5] = Motion.time() + delay;
        b[6] = shade;
        b[7] = ((float) Math.random() - 0.5f) * 14;
        until = Math.max(until, Motion.time() + LIFE + delay);
        thrown = System.nanoTime();
    }

    /** A few chips where something was pressed. */
    public static void chips(Mats mat, float x, float y, int n) {
        if (Motion.reduced()) {
            return;
        }
        for (int i = 0; i < n; i++) {
            float a = (float) (Math.random() * Math.PI * 2);
            float v = 40 + (float) Math.random() * 80;
            bit(mat, x, y, 2.5f + (float) Math.random() * 3, (float) Math.cos(a) * v, (float) Math.sin(a) * v - 50, 1.1f, 0);
        }
    }

    /** Nothing may break for a moment: the game itself is about to take the screen away and give it back. */
    public static void hush(float seconds) {
        quiet = Motion.time() + seconds;
        count = 0;
    }

    public static void draw(GuiGraphicsExtractor g) {
        float now = Motion.time();
        if (until == 0) {
            return;
        }
        if (now > until || System.nanoTime() - thrown > LIMIT) {
            until = 0;
            java.util.Arrays.fill(BIT_MAT, null);
            return;
        }
        Mesh m = Mesh.stone();
        for (int i = 0; i < MAX; i++) {
            Mats mat = BIT_MAT[i];
            if (mat == null) {
                continue;
            }
            float[] b = BITS[i];
            float t = now - b[5];
            if (t > LIFE) {
                BIT_MAT[i] = null;
                continue;
            }
            t = Math.max(0, t);
            TextureAtlasSprite s = mat.sprite();
            if (s == null) {
                continue;
            }
            float x = b[0] + b[2] * t;
            float y = b[1] + b[3] * t + 420 * t * t;
            float k = 1.0f - t / LIFE;
            float r = b[4] * 0.5f * Math.min(1.0f, k * 1.6f);
            float a = b[7] * t;
            float c = (float) Math.cos(a) * r;
            float d = (float) Math.sin(a) * r;
            Slab.tile(m, s, x - c + d, y - d - c, x - c - d, y - d + c, x + c - d, y + d + c, x + c + d, y + d - c, 1, 1,
                    Slab.alpha(mat.tint, Math.min(1.0f, k * 2.2f)), b[6], b[6] * 0.8f);
        }
        m.draw(g);
    }
}
