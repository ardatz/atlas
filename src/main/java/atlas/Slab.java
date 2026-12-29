package atlas;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

/**
 * A block of material floating in front of the screen. Its back is nearer to the vanishing point than its front, so
 * the sides show or hide as the pointer moves; its front is paved with whole block textures that fly in when it is
 * built; and it is lit by the torch the pointer carries.
 */
public final class Slab {
    /** Side of one block texture in interface pixels. */
    public static final float TILE = 16.0f;
    private static float mouseX;
    private static float mouseY;
    private static float vanishX;
    private static float vanishY;
    private static float torch = 1.0f;

    private Slab() {
    }

    /** Where the pointer is; everything drawn after this is lit from there. */
    public static void light(float mx, float my, float width, float height, float strength) {
        mouseX = mx;
        mouseY = my;
        torch = strength;
        float follow = Motion.idle() * 0.35f;
        vanishX = width * 0.5f + (mx - width * 0.5f) * follow;
        vanishY = height * 0.42f + (my - height * 0.5f) * follow;
    }

    public static float mouseX() {
        return mouseX;
    }

    public static float mouseY() {
        return mouseY;
    }

    /** Colour of a point of a surface under the torch. */
    public static int lit(int argb, float x, float y, float shade) {
        float dx = x - mouseX;
        float dy = y - mouseY;
        float near = torch * 5200.0f / (5200.0f + dx * dx + dy * dy);
        near *= near;
        float r = (argb >> 16 & 255) * (shade + near * 0.75f);
        float g = (argb >> 8 & 255) * (shade + near * 0.55f);
        float b = (argb & 255) * (shade + near * 0.30f);
        return argb & 0xFF000000 | Math.min(255, (int) r) << 16 | Math.min(255, (int) g) << 8 | Math.min(255, (int) b);
    }

    public static int alpha(int argb, float a) {
        return (int) ((argb >>> 24) * Motion.clamp01(a)) << 24 | argb & 0xFFFFFF;
    }

    public static int mix(int a, int b, float t) {
        int out = 0;
        for (int s = 0; s < 32; s += 8) {
            int x = a >>> s & 255;
            int y = b >>> s & 255;
            out |= Math.round(x + (y - x) * t) << s;
        }
        return out;
    }

    /** One textured quad with the torch on each corner. */
    public static void tile(Mesh m, TextureAtlasSprite s, float ax, float ay, float bx, float by, float cx, float cy,
                            float dx, float dy, float uw, float vh, int argb, float top, float bottom) {
        float u0 = s.getU0();
        float v0 = s.getV0();
        float u1 = u0 + (s.getU1() - u0) * uw;
        float v1 = v0 + (s.getV1() - v0) * vh;
        if ((bx - ax) * (cy - ay) - (by - ay) * (cx - ax) + (cx - ax) * (dy - ay) - (cy - ay) * (dx - ax) > 0.0f) {
            m.vertex(ax, ay, u0, v0, lit(argb, ax, ay, top));
            m.vertex(dx, dy, u1, v0, lit(argb, dx, dy, top));
            m.vertex(cx, cy, u1, v1, lit(argb, cx, cy, bottom));
            m.vertex(bx, by, u0, v1, lit(argb, bx, by, bottom));
            return;
        }
        m.vertex(ax, ay, u0, v0, lit(argb, ax, ay, top));
        m.vertex(bx, by, u0, v1, lit(argb, bx, by, bottom));
        m.vertex(cx, cy, u1, v1, lit(argb, cx, cy, bottom));
        m.vertex(dx, dy, u1, v0, lit(argb, dx, dy, top));
    }

    /**
     * @param depth  thickness in pixels as seen at the edge of the screen
     * @param shade  brightness without the torch
     * @param build  0 to 1: how many of its tiles have arrived
     */
    public static void draw(GuiGraphicsExtractor g, Mats mat, float x, float y, float w, float h, float depth,
                            float shade, float build, float alpha) {
        if (w <= 0.5f || h <= 0.5f || alpha <= 0.01f || build <= 0.001f) {
            return;
        }
        TextureAtlasSprite s = mat.sprite();
        if (s == null) {
            flat(g, x, y, w, h, depth, shade, build, alpha);
            return;
        }
        if (alpha > 0.5f && build > 0.5f) {
            Debris.seen(g, mat, x, y, w, h, shade);
        }
        shade *= 1.55f;
        int tint = alpha(mat.tint, alpha);
        float k = depth / 240.0f;
        float x1 = x + w;
        float y1 = y + h;
        // the four corners of the back
        float bx0 = x + (vanishX - x) * k;
        float by0 = y + (vanishY - y) * k;
        float bx1 = x1 + (vanishX - x1) * k;
        float by1 = y1 + (vanishY - y1) * k;
        if (build > 0.75f && alpha > 0.3f) {
            shadow(g, Math.min(x, bx0), Math.min(y, by0), Math.max(x1, bx1), Math.max(y1, by1), alpha * (build - 0.75f) * 4.0f);
        }
        Mesh m = Mesh.stone();
        if (build > 0.6f) {
            float sideShade = shade * 0.42f;
            if (by1 > y1 + 0.2f) side(m, s, x, y1, x1, y1, bx1, by1, bx0, by1, w, tint, sideShade * 0.8f);
            if (by0 < y - 0.2f) side(m, s, x1, y, x, y, bx0, by0, bx1, by0, w, tint, sideShade * 1.7f);
            if (bx0 < x - 0.2f) side(m, s, x, y, x, y1, bx0, by1, bx0, by0, h, tint, sideShade * 1.2f);
            if (bx1 > x1 + 0.2f) side(m, s, x1, y1, x1, y, bx1, by0, bx1, by1, h, tint, sideShade * 1.2f);
        }
        int cols = (int) Math.ceil(w / TILE - 0.01f);
        int rows = (int) Math.ceil(h / TILE - 0.01f);
        // large panels are paved with larger blocks so that the count stays small
        float size = TILE;
        while (cols * rows > 420) {
            size *= 2.0f;
            cols = (int) Math.ceil(w / size - 0.01f);
            rows = (int) Math.ceil(h / size - 0.01f);
        }
        boolean moving = build < 1.0f;
        for (int r = 0; r < rows; r++) {
            float ty = y + r * size;
            float th = Math.min(size, y1 - ty);
            float top = shade * (1.12f - 0.24f * (ty - y) / h);
            float bottom = shade * (1.12f - 0.24f * (ty + th - y) / h);
            for (int c = 0; c < cols; c++) {
                float tx = x + c * size;
                float tw = Math.min(size, x1 - tx);
                float t = 1.0f;
                if (moving) {
                    float order = (c + r * 1.4f) / (cols + rows * 1.4f) * 0.55f + Motion.hash(c * 31 + r * 97) * 0.15f;
                    t = Motion.outBack((build - order) / 0.3f);
                    if (t <= 0.02f) {
                        continue;
                    }
                }
                float cx = tx + tw * 0.5f;
                float cy = ty + th * 0.5f;
                float hw = tw * 0.5f * t;
                float hh = th * 0.5f * t;
                float drop = (1.0f - Math.min(1.0f, t)) * -14.0f;
                tile(m, s, cx - hw, cy - hh + drop, cx - hw, cy + hh + drop, cx + hw, cy + hh + drop, cx + hw,
                        cy - hh + drop, tw / size, th / size, tint, top, bottom);
            }
        }
        m.draw(g);
        if (build > 0.9f) {
            float a = alpha * (build - 0.9f) * 10.0f;
            Mesh edge = Mesh.ink();
            edge.rect(x, y, x1, y + 0.67f, lit(alpha(0x70FFFFFF, a), x + w * 0.5f, y, 0.8f));
            edge.rect(x, y, x + 0.67f, y1, alpha(0x38FFFFFF, a));
            edge.rect(x, y1 - 0.67f, x1, y1, alpha(0x80000000, a));
            edge.rect(x1 - 0.67f, y, x1, y1, alpha(0x60000000, a));
            edge.draw(g);
        }
    }

    private static void side(Mesh m, TextureAtlasSprite s, float ax, float ay, float dx, float dy, float cx, float cy,
                             float bx, float by, float length, int tint, float shade) {
        int n = Math.max(1, (int) Math.ceil(length / 32.0f));
        for (int i = 0; i < n; i++) {
            float f0 = i / (float) n;
            float f1 = (i + 1) / (float) n;
            tile(m, s, ax + (dx - ax) * f0, ay + (dy - ay) * f0, bx + (cx - bx) * f0, by + (cy - by) * f0,
                    bx + (cx - bx) * f1, by + (cy - by) * f1, ax + (dx - ax) * f1, ay + (dy - ay) * f1,
                    1.0f, 0.5f, tint, shade, shade * 0.55f);
        }
    }

    /** Before any texture is loaded. */
    private static void flat(GuiGraphicsExtractor g, float x, float y, float w, float h, float depth, float shade,
                             float build, float alpha) {
        Mesh m = Mesh.ink();
        float ww = w * Motion.outCubic(build);
        int c = lit(0xFF5A6070, x + w * 0.5f, y, shade);
        m.rect(x, y + h, x + ww, y + h + depth * 0.25f, alpha(0xFF15171C, alpha));
        m.gradient(x, y, x + ww, y + h, alpha(c, alpha), alpha(mix(c, 0xFF000000, 0.35f), alpha));
        m.draw(g);
    }

    /** The dark, soft shape a slab leaves on what is behind it. */
    public static void shadow(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1, float a) {
        Mesh m = Mesh.ink();
        float r = 9.0f;
        int in = (int) (90 * Motion.clamp01(a)) << 24;
        y0 += 4;
        m.rect(x0, y1, x1, y1 + 5, in); // the strip the slab itself does not hide
        y1 += 5;
        m.quad(x0 - r, y0 - r, x0, y0, x1, y0, x1 + r, y0 - r, 0, in, in, 0);
        m.quad(x0, y1, x0 - r, y1 + r, x1 + r, y1 + r, x1, y1, in, 0, 0, in);
        m.quad(x0 - r, y0 - r, x0 - r, y1 + r, x0, y1, x0, y0, 0, 0, in, in);
        m.quad(x1, y0, x1, y1, x1 + r, y1 + r, x1 + r, y0 - r, in, in, 0, 0);
        m.draw(g);
    }

    /** A turning block, drawn from the block textures: top, left and right face. */
    public static void cube(GuiGraphicsExtractor g, Mats top, Mats side, float cx, float cy, float size, float turn,
                            float tilt, float shade, float alpha) {
        if (side == Mats.HEADS) {
            Icons.heads(g, cx, cy, size, turn, tilt, shade, alpha);
            return;
        }
        if (top == side) {
            side = side.body();
            top = side.lid();
        }
        TextureAtlasSprite t = top.sprite();
        TextureAtlasSprite s = side.sprite();
        if (t == null || alpha <= 0.01f || size < 0.5f) {
            return;
        }
        flank = side.flank().sprite();
        Mesh m = Mesh.stone();
        cube(m, t, s, alpha(top.tint, alpha), alpha(side.tint, alpha), cx, cy, size, size, turn, tilt, shade);
        flank = null;
        m.draw(g);
    }

    private static TextureAtlasSprite flank;

    /** @param tall height of the block, for columns and thin plates */
    public static void cube(Mesh m, TextureAtlasSprite t, TextureAtlasSprite s, int topTint, int sideTint, float cx,
                            float cy, float size, float tall, float turn, float tilt, float shade) {
        float r = size * 0.7071f;
        float st = (float) Math.sin(tilt);
        float ct = (float) Math.cos(tilt);
        float h = tall * 0.5f * ct;
        // the corners go round the vertical axis
        float a0 = turn - (float) Math.floor(turn / (Math.PI / 2)) * (float) (Math.PI / 2) + (float) (Math.PI / 4);
        float[] px = X4.get();
        float[] pz = Z4.get();
        for (int i = 0; i < 4; i++) {
            px[i] = (float) Math.cos(a0 + i * Math.PI / 2) * r;
            pz[i] = (float) Math.sin(a0 + i * Math.PI / 2) * r;
        }
        float e = shade;
        // the lid, seen from above
        tile(m, t, cx + px[2], cy - h + pz[2] * st, cx + px[1], cy - h + pz[1] * st, cx + px[0], cy - h + pz[0] * st,
                cx + px[3], cy - h + pz[3] * st, 1, 1, topTint, e * 1.1f, e * 1.1f);
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4;
            if (px[i] <= px[j] + 0.01f) {
                continue; // faces away
            }
            float light = 0.52f + 0.38f * Motion.clamp01((pz[j] - pz[i]) / (2.0f * r) + 0.5f);
            int face = i - (int) Math.floor(turn / (Math.PI / 2)) & 3;
            tile(m, flank != null && face != 1 ? flank : s, cx + px[j], cy - h + pz[j] * st, cx + px[j], cy + h + pz[j] * st, cx + px[i], cy + h + pz[i] * st,
                    cx + px[i], cy - h + pz[i] * st, 1, Math.min(1.0f, tall / size), sideTint, e * light, e * light * 0.85f);
        }
    }

    private static final ThreadLocal<float[]> X4 = ThreadLocal.withInitial(() -> new float[4]);
    private static final ThreadLocal<float[]> Z4 = ThreadLocal.withInitial(() -> new float[4]);
}
