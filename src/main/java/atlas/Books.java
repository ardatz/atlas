package atlas;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.client.gui.screens.inventory.BookSignScreen;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.client.renderer.RenderPipelines;

/**
 * Books that are handled: one comes up closed and its cover swings open, a leaf goes over when the page changes, and it
 * is shut and put down again when the screen closes. The paper is the picture the game or a resource pack gives.
 */
public final class Books {
    private static final float OPEN = 0.62f;
    private static final float TURN = 0.38f;
    private static final float SHUT = 0.42f;
    private static final int TOP = 2;
    /** Where the cover and the paper lie in the picture of the book. */
    private static final float[] COVER = {20, 1, 146, 180};
    private static final float[] PAPER = {27, 8, 130, 164};

    private static Screen now;
    private static int page;
    private static float born;
    private static float turned;
    private static int way;
    private static float seen;

    private Books() {
    }

    private static boolean still() {
        return Atlas.off() || Motion.reduced();
    }

    private static boolean book(Screen s) {
        return s instanceof BookViewScreen || s instanceof BookEditScreen || s instanceof BookSignScreen;
    }

    /** Once a frame, before anything of the book is drawn. */
    public static void frame(Screen s, int at) {
        float t = Motion.time();
        if (now != s) {
            if (now != null && t - seen < 0.25f && t >= seen) { // from writing to signing and back is a page, not another book
                turned = t;
                way = s instanceof BookSignScreen ? 1 : -1;
            } else {
                born = t;
                turned = -9;
            }
            now = s;
        } else if (at != page && t - born > 0.4f) { // a lectern tells its page a moment after it opens
            turned = t;
            way = at > page ? 1 : -1;
        }
        page = at;
        seen = t;
    }

    /** The book rises into view. Always followed by a pop. */
    public static void enter(GuiGraphicsExtractor g, Screen s) {
        g.pose().pushMatrix();
        float age = age(born);
        if (still() || now != s || age > 0.4f) {
            return;
        }
        place(g, (1 - Motion.outCubic(age / 0.4f)) * 0.55f);
    }

    /** 0 lies in front of you, 1 is out of the picture below. */
    private static void place(GuiGraphicsExtractor g, float away) {
        float cx = g.guiWidth() * 0.5f;
        g.pose().translate(cx, TOP + 91 + away * g.guiHeight());
        g.pose().rotate(away * 0.35f);
        g.pose().scale(1 - away * 0.25f, 1 - away * 0.25f);
        g.pose().translate(-cx, -TOP - 91);
    }

    private static float age(float since) {
        float t = Motion.time() - since;
        return t < 0 ? 9 : t;
    }

    /** What lies over the page: the cover on its way, or a leaf. */
    public static void over(GuiGraphicsExtractor g, Screen s) {
        if (still() || now != s) {
            return;
        }
        float age = age(born);
        if (age < OPEN) {
            g.nextStratum();
            cover(g, Motion.smooth(Motion.clamp01((age - 0.14f) / (OPEN - 0.14f))));
            return;
        }
        float u = age(turned) / TURN;
        if (u >= 1.3f) {
            return;
        }
        g.nextStratum();
        if (way > 0) {
            if (u < 1) {
                leaf(g, Motion.smooth(u), u);
            }
        } else { // the leaf that comes back is blank until it lies flat
            float left = g.guiWidth() * 0.5f - 96;
            float gone = 1 - Motion.clamp01((u - 1) / 0.3f);
            Mesh m = Mesh.picture(paper());
            strip(m, left + PAPER[0], TOP + PAPER[1], left + PAPER[0] + PAPER[2], TOP + PAPER[1] + PAPER[3], 1, 1,
                    PAPER[0], PAPER[0] + PAPER[2], PAPER[1], PAPER[1] + PAPER[3], Slab.alpha(0xFFFFFFFF, gone));
            m.draw(g);
            if (u < 1) {
                leaf(g, 1 - Motion.smooth(u), u);
            }
        }
    }

    /** After the screen is gone: the cover falls shut and the book goes down. */
    public static void after(GuiGraphicsExtractor g) {
        if (now == null) {
            return;
        }
        Screen s = Minecraft.getInstance().gui.screen();
        if (book(s)) {
            return;
        }
        float age = age(seen);
        if (s != null || still() || age >= SHUT || Minecraft.getInstance().level == null) {
            now = null;
            return;
        }
        float down = Motion.clamp01((age - 0.16f) / (SHUT - 0.16f));
        g.nextStratum();
        g.pose().pushMatrix();
        place(g, down * down);
        g.blit(RenderPipelines.GUI_TEXTURED, BookViewScreen.BOOK_LOCATION, (g.guiWidth() - 192) / 2, TOP, 0, 0, 192, 192, 256, 256);
        cover(g, 1 - Motion.smooth(Motion.clamp01(age / 0.24f)));
        g.pose().popMatrix();
    }

    private static TextureSetup paper() {
        var t = Minecraft.getInstance().getTextureManager().getTexture(BookViewScreen.BOOK_LOCATION);
        return TextureSetup.singleTexture(t.getTextureView(), t.getSampler());
    }

    private static void leaf(GuiGraphicsExtractor g, float over, float u) {
        Mesh m = Mesh.picture(paper());
        float left = g.guiWidth() * 0.5f - 96;
        float bend = 0.9f * (float) Math.sin(Math.PI * Motion.clamp01(u)) * way;
        fold(m, left, PAPER, over, bend, 14, true);
        m.draw(g);
    }

    private static void cover(GuiGraphicsExtractor g, float open) {
        if (open >= 0.995f) {
            return;
        }
        Mesh m = Mesh.ink();
        fold(m, g.guiWidth() * 0.5f - 96, COVER, open * 0.97f, 0, 12, false);
        m.draw(g);
    }

    /** A sheet hinged at its left edge, {@code over} of the way from lying on the book to lying left of it. */
    private static void fold(Mesh m, float left, float[] r, float over, float bend, int parts, boolean paper) {
        float cx = left + 96;
        float cy = TOP + 91;
        float x = left + r[0];
        float z = 0;
        float y0 = TOP + r[1] - cy;
        float y1 = y0 + r[3];
        float step = r[2] / parts;
        float seen = 1 - Motion.clamp01((over - 0.62f) / 0.36f); // nothing is there for it to lie on
        for (int i = 0; i < parts; i++) {
            float a = Math.clamp((float) Math.PI * over + bend * (0.5f - (i + 0.5f) / parts), 0, (float) Math.PI);
            float nx = x + (float) Math.cos(a) * step;
            float nz = z + (float) Math.sin(a) * step;
            float p = 1 + z / 520;
            float q = 1 + nz / 520;
            float ax = cx + (x - cx) * p;
            float bx = cx + (nx - cx) * q;
            float light = a < Math.PI / 2 ? 1 - 0.38f * (float) Math.sin(a) : 0.62f + 0.2f * (float) -Math.cos(a);
            float t0 = i / (float) parts;
            float t1 = (i + 1) / (float) parts;
            if (paper) {
                // no letters on it, and the margin that the picture has at its right edge
                strip(m, ax, cy + y0, bx, cy + y1, p, q, r[0] + r[2] * t0, r[0] + r[2] * t1, r[1], r[1] + r[3], shade(0xFFFFFFFF, light, seen));
            } else {
                leather(m, ax, bx, cy, y0, y1, p, q, i, parts, a > Math.PI / 2, light, seen);
            }
            x = nx;
            z = nz;
        }
    }

    private static void leather(Mesh m, float ax, float bx, float cy, float y0, float y1, float p, float q, int i, int parts, boolean inside, float light, float seen) {
        band(m, ax, bx, cy, y0, y1, p, q, shade(0xFF1C0F00, light, seen));
        boolean edge = i == 0 || i == parts - 1;
        band(m, ax, bx, cy, y0 + 2, y1 - 2, p, q, shade(inside ? 0xFFD1BFA1 : i == 0 ? 0xFF4C1A0B : 0xFF87412C, light, seen));
        if (inside) {
            return;
        }
        band(m, ax, bx, cy, y0 + 2, y0 + 5, p, q, shade(0xFF9C5238, light, seen));
        band(m, ax, bx, cy, y1 - 6, y1 - 2, p, q, shade(0xFF652816, light, seen));
        int gold = shade(0xFFE8B84A, light, seen);
        if (i == 1 || i == parts - 2) { // a gold line all round
            band(m, ax, bx, cy, y0 + 12, y1 - 12, p, q, shade(0xFFB98A32, light, seen));
        } else if (!edge) {
            band(m, ax, bx, cy, y0 + 12, y0 + 15, p, q, gold);
            band(m, ax, bx, cy, y1 - 15, y1 - 12, p, q, gold);
        }
        int mid = Math.min(Math.abs(i - (parts / 2 - 1)), Math.abs(i - parts / 2));
        if (mid < 3) { // and a stone in the middle
            float h = 30 - mid * 11;
            band(m, ax, bx, cy, -h, h, p, q, gold);
            if (mid < 2) {
                band(m, ax, bx, cy, -h + 7, h - 7, p, q, shade(mid == 0 ? 0xFF35B8A4 : 0xFF1F8478, light, seen));
            }
        }
    }

    private static void band(Mesh m, float ax, float bx, float cy, float y0, float y1, float p, float q, int argb) {
        m.quad(ax, cy + y0 * p, ax, cy + y1 * p, bx, cy + y1 * q, bx, cy + y0 * q, argb);
    }

    private static int shade(int argb, float light, float alpha) {
        return Slab.alpha(Slab.mix(0xFF000000, argb, light), alpha);
    }

    private static void strip(Mesh m, float ax, float y0, float bx, float y1, float p, float q, float u0, float u1, float v0, float v1, int argb) {
        float cy = TOP + 91;
        float at = cy + (y0 - cy) * p;
        float ab = cy + (y1 - cy) * p;
        float bt = cy + (y0 - cy) * q;
        float bb = cy + (y1 - cy) * q;
        float k = 1 / 256f;
        if (bx < ax) { // seen from behind: wound the other way round
            m.vertex(bx, bt, u1 * k, v0 * k, argb);
            m.vertex(bx, bb, u1 * k, v1 * k, argb);
            m.vertex(ax, ab, u0 * k, v1 * k, argb);
            m.vertex(ax, at, u0 * k, v0 * k, argb);
            return;
        }
        m.vertex(ax, at, u0 * k, v0 * k, argb);
        m.vertex(ax, ab, u0 * k, v1 * k, argb);
        m.vertex(bx, bb, u1 * k, v1 * k, argb);
        m.vertex(bx, bt, u1 * k, v0 * k, argb);
    }
}
