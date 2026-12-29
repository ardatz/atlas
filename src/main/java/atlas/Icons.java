package atlas;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;

/** Small solid shapes that no block texture gives: a heart, a haunch, two players' heads. */
public final class Icons {
    private static final String[] HEART = {
            "..###.###..",
            ".#**##+++#.",
            "#**+##++++#",
            "#*+++++++-#",
            "#++++++++-#",
            "#+++++++--#",
            ".#+++++--#.",
            "..#+++--#..",
            "...#+--#...",
            "....#-#....",
            ".....#....."};
    private static final String[] HAUNCH = {
            "...####....",
            "..#**++#...",
            ".#**++++#..",
            "#**+++++-#.",
            "#*++++++-#.",
            "#+++++++-#.",
            ".#+++++--#.",
            "..#++---#o.",
            "...####ooo.",
            "........ooo",
            ".........o."};
    private static final String[] PLATE = {
            "###.....###",
            "#**#...#++#",
            "#*++###++-#",
            "#*+++++++-#",
            "###*++++###",
            "..#*+++-#..",
            "..#*+++-#..",
            "..#*+++-#..",
            "..#*+++-#..",
            "..#++---#..",
            "..#######.."};
    private static final int[][] PLATE_RUNS = runs(PLATE);
    /** Runs of equal pixels: x0, x1, y, kind. */
    private static final int[][] HEART_RUNS = runs(HEART);
    private static final int[][] HAUNCH_RUNS = runs(HAUNCH);

    private Icons() {
    }

    private static int[][] runs(String[] rows) {
        java.util.List<int[]> out = new java.util.ArrayList<>();
        for (int y = 0; y < rows.length; y++) {
            String r = rows[y];
            for (int x = 0; x < r.length(); ) {
                int e = x;
                while (e < r.length() && r.charAt(e) == r.charAt(x)) {
                    e++;
                }
                if (r.charAt(x) != '.') {
                    out.add(new int[]{x, e, y, r.charAt(x)});
                }
                x = e;
            }
        }
        return out.toArray(int[][]::new);
    }

    /**
     * @param turn  how far it has swung to the side, in radians
     * @param left  share that is filled, from the left edge
     * @param right share that is filled, from the right edge
     */
    private static void shape(Mesh m, int[][] runs, float cx, float cy, float size, float turn, float left, float right, int color, int rim, int bone) {
        float px = size / 11;
        float c = Math.abs((float) Math.cos(turn));
        float s = (float) Math.sin(turn);
        // thickness, seen as a darker copy behind and to the side
        float dx = -s * 2.2f * px;
        float dy = 0.8f * px;
        int deep = Slab.mix(rim, 0xFF000000, 0.45f);
        for (int[] r : runs) {
            float x0 = cx + (r[0] - 5.5f) * px * c;
            float x1 = cx + (r[1] - 5.5f) * px * c;
            float y0 = cy + (r[2] - 5.5f) * px;
            int back = r[3] == 'o' ? Slab.mix(bone, 0xFF000000, 0.45f) : deep;
            m.rect(Math.min(x0, x0 + dx), y0 + dy, Math.max(x1, x1 + dx), y0 + px + dy, back);
        }
        int light = Slab.mix(color, 0xFFFFFFFF, 0.55f);
        int dark = Slab.mix(color, 0xFF000000, 0.28f);
        int empty = Slab.alpha(0xFF1A1C26, (color >>> 24) / 255.0f);
        for (int[] r : runs) {
            for (int part = 0; part < 2; part++) {
                // each run is cut where the filling ends
                float a = r[0];
                float b = r[1];
                float cut0 = 11 * (1 - right);
                float cut1 = 11 * left;
                boolean full = part == 0;
                if (r[3] == '#') {
                    if (part == 1) {
                        continue;
                    }
                } else if (full) {
                    a = Math.max(a, cut0);
                    b = Math.min(b, cut1);
                } else if (left < 1) {
                    a = Math.max(a, cut1);
                } else {
                    b = Math.min(b, cut0);
                }
                if (b <= a) {
                    continue;
                }
                int argb = switch (r[3]) {
                    case '#' -> rim;
                    case 'o' -> full ? bone : Slab.mix(empty, bone, 0.25f);
                    case '*' -> full ? light : empty;
                    case '-' -> full ? dark : empty;
                    default -> full ? color : empty;
                };
                float y0 = cy + (r[2] - 5.5f) * px;
                m.rect(cx + (a - 5.5f) * px * c, y0, cx + (b - 5.5f) * px * c, y0 + px, argb);
            }
        }
    }

    public static void heart(Mesh m, float cx, float cy, float size, float turn, float fill, int color) {
        shape(m, HEART_RUNS, cx, cy, size, turn, fill, 1, color, Slab.alpha(0xFF2A0508, (color >>> 24) / 255.0f), 0xFFFFFFFF);
    }

    public static void haunch(Mesh m, float cx, float cy, float size, float turn, float fill, int color) {
        float a = (color >>> 24) / 255.0f;
        shape(m, HAUNCH_RUNS, cx, cy, size, turn, 1, fill, color, Slab.alpha(0xFF2E1505, a), Slab.alpha(0xFFF4EBDA, a));
    }

    private static final String[] BIN = {
            ".#########.",
            ".#*+|+|-|#.",
            ".#*+|+|-|#.",
            ".#*+|+|-|#.",
            ".#*+|+|-|#.",
            ".#*+|+|-|#.",
            "..#+|+|-#..",
            "..#######.."};
    private static final String[] LID = {
            "...#####...",
            "...#...#...",
            "###########",
            "#**++++++-#"};

    /** A red bin. Its lid opens as far as {@code open} says. */
    public static void bin(Mesh m, float cx, float cy, float size, float open, float alpha) {
        float px = size / 12;
        if (px <= 0.02f || alpha <= 0.02f) {
            return;
        }
        m.glow(cx, cy, size * 0.95f, Slab.alpha(0xFFFF4030, 0.40f * open * alpha));
        float x0 = cx - 5.5f * px;
        pixels(m, BIN, x0, cy - 2 * px, px, 0, 0, alpha);
        // the lid turns about its left end
        pixels(m, LID, x0, cy - 6 * px - open * px, px, -0.42f * open, 4 * px, alpha);
    }

    private static void pixels(Mesh m, String[] rows, float x, float y, float px, float turn, float pivotY, float alpha) {
        float c = (float) Math.cos(turn);
        float s = (float) Math.sin(turn);
        for (int[] r : runs(rows)) {
            int color = Slab.alpha(switch (r[3]) {
                case '#' -> 0xFF4A0A0E;
                case '*' -> 0xFFFF8A7A;
                case '-' -> 0xFFB01E24;
                case '|' -> 0xFF8A141A;
                default -> 0xFFE0353A;
            }, alpha);
            float ax = r[0] * px;
            float bx = r[1] * px;
            float ay = r[2] * px - pivotY;
            float by = ay + px;
            float oy = y + pivotY;
            m.quad(x + ax * c - ay * s, oy + ax * s + ay * c, x + ax * c - by * s, oy + ax * s + by * c,
                    x + bx * c - by * s, oy + bx * s + by * c, x + bx * c - ay * s, oy + bx * s + ay * c, color);
        }
    }

    /** Only the outline of a haunch, nothing inside it. The part that is not filled, on the left, is faint. */
    public static void hollow(Mesh m, float cx, float cy, float size, float fill, int color) {
        float px = size / 11;
        float cut = 11 * (1 - fill);
        for (int[] r : HAUNCH_RUNS) {
            if (r[3] != '#' && r[3] != 'o') {
                continue;
            }
            float y0 = cy + (r[2] - 5.5f) * px;
            float mid = Math.clamp(cut, r[0], r[1]);
            if (mid > r[0]) {
                m.rect(cx + (r[0] - 5.5f) * px, y0, cx + (mid - 5.5f) * px, y0 + px, Slab.alpha(color, 0.3f));
            }
            if (mid < r[1]) {
                m.rect(cx + (mid - 5.5f) * px, y0, cx + (r[1] - 5.5f) * px, y0 + px, color);
            }
        }
    }

    /** Armour: a chestplate in the metal it is made of. */
    public static void plate(Mesh m, float cx, float cy, float size, float turn, int color) {
        shape(m, PLATE_RUNS, cx, cy, size, turn, 1, 1, color, Slab.mix(color, 0xFF0A0B12, 0.78f), 0);
    }

    /** The light a haunch stands in while there is hidden hunger left: an outline that follows its shape, from the right. */
    public static void halo(Mesh m, float cx, float cy, float size, float turn, float fill, int color) {
        if (fill <= 0.01f) {
            return;
        }
        float px = size / 11;
        float c = Math.abs((float) Math.cos(turn));
        float cut = fill >= 1 ? -9 : cx + (11 * (1 - fill) - 5.5f) * px * c;
        for (int[] r : HAUNCH_RUNS) {
            float x0 = Math.max(cut, cx + (r[0] - 5.5f) * px * c - px * 1.15f);
            float x1 = cx + (r[1] - 5.5f) * px * c + px * 1.15f;
            float y0 = cy + (r[2] - 5.5f) * px;
            if (x1 > x0) {
                m.rect(x0, y0 - px * 1.15f, x1, y0 + px * 2.15f, color);
            }
        }
    }

    // ---- heads -------------------------------------------------------------------------------------------------------

    private static final Identifier ONE = Identifier.withDefaultNamespace("textures/entity/player/slim/alex.png");
    private static final Identifier TWO = Identifier.withDefaultNamespace("textures/entity/player/wide/steve.png");

    /** Two player heads side by side: other people. */
    public static void heads(GuiGraphicsExtractor g, float cx, float cy, float size, float turn, float tilt, float shade, float alpha) {
        head(g, ONE, cx + size * 0.44f, cy - size * 0.26f, size * 0.76f, 0.35f - turn, 0.26f, shade * 1.05f, alpha);
        head(g, TWO, cx - size * 0.26f, cy + size * 0.12f, size * 0.92f, turn - 0.25f, 0.26f, shade * 1.25f, alpha);
    }

    private static final float[] PX = new float[4];
    private static final float[] PZ = new float[4];
    /** Skin squares of the four sides, in the order the corners go round: face, one ear, back of the head, other ear. */
    private static final int[] SIDE = {8, 0, 24, 16};

    private static void head(GuiGraphicsExtractor g, Identifier skin, float cx, float cy, float size, float turn, float tilt, float shade, float alpha) {
        AbstractTexture t = Minecraft.getInstance().getTextureManager().getTexture(skin);
        TextureSetup setup;
        try {
            setup = TextureSetup.singleTexture(t.getTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
        } catch (IllegalStateException notYet) {
            return;
        }
        Mesh m = Mesh.picture(setup);
        float r = size * 0.7071f;
        float st = (float) Math.sin(tilt);
        float h = size * 0.5f * (float) Math.cos(tilt);
        for (int i = 0; i < 4; i++) {
            double a = turn + Math.PI / 4 + i * Math.PI / 2;
            PX[i] = (float) Math.cos(a) * r;
            PZ[i] = (float) Math.sin(a) * r * st;
        }
        int top = tone(shade * 1.25f, alpha);
        put(m, cx + PX[2], cy - h + PZ[2], 8, 0, top);
        put(m, cx + PX[1], cy - h + PZ[1], 8, 8, top);
        put(m, cx + PX[0], cy - h + PZ[0], 16, 8, top);
        put(m, cx + PX[3], cy - h + PZ[3], 16, 0, top);
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4;
            if (PX[i] <= PX[j] + 0.01f) {
                continue;
            }
            int c = tone(shade * (0.75f + 0.35f * Motion.clamp01((PZ[j] - PZ[i]) / (2 * r * st) + 0.5f)), alpha);
            int u = SIDE[i];
            put(m, cx + PX[j], cy - h + PZ[j], u, 8, c);
            put(m, cx + PX[j], cy + h + PZ[j], u, 16, c);
            put(m, cx + PX[i], cy + h + PZ[i], u + 8, 16, c);
            put(m, cx + PX[i], cy - h + PZ[i], u + 8, 8, c);
        }
        m.draw(g);
    }

    private static int tone(float s, float alpha) {
        int c = (int) (Math.min(1, s) * 255);
        return (int) (alpha * 255) << 24 | c << 16 | c << 8 | c;
    }

    private static void put(Mesh m, float x, float y, float u, float v, int argb) {
        m.vertex(x, y, u / 64, v / 64, argb);
    }
}
