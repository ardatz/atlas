package atlas;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;

/**
 * Where the pieces of the game screen stand. A piece nobody has moved stays where it is drawn; a moved one keeps its
 * distance from the nearest corner, edge or middle of the picture, so it stays in place in any window.
 */
public final class Layout {
    public enum Part {
        BELT("Eşya çubuğu", Atlas.Set.HOTBAR),
        HEALTH("Can", Atlas.Set.VITALS),
        ARMOUR("Zırh", Atlas.Set.VITALS),
        HUNGER("Açlık", Atlas.Set.VITALS),
        AIR("Hava", Atlas.Set.VITALS),
        MOUNT("Binek canı", Atlas.Set.VITALS),
        XP("Deneyim", Atlas.Set.HOTBAR),
        LEVEL("Seviye", Atlas.Set.HOTBAR),
        NAME("Eşya adı", Atlas.Set.HOTBAR),
        MESSAGE("Kısa ileti", Atlas.Set.HOTBAR),
        INFO("Konum ve saat", Atlas.Set.INFO),
        COMPASS("Ufuk pusulası", Atlas.Set.HORIZON),
        BOSS("Boss çubuğu", Atlas.Set.BOSS),
        EFFECTS("Etkiler", Atlas.Set.EFFECTS),
        SIDEBAR("Yan tablo", Atlas.Set.SIDEBAR),
        CHAT("Sohbet", Atlas.Set.CHAT),
        TITLE("Büyük yazı", null),
        TOAST("Bildirimler", null);

        public final String label;
        private final Atlas.Set shown;
        private boolean moved;
        private float ax;
        private float ay;
        private float dx;
        private float dy;
        /** Room it needs beside itself, for what it does not always show. */
        private float left;
        private float right;
        /** Where it was last drawn. */
        float x;
        float y;
        float w;
        float h;
        private float slideX;
        private float slideY;

        Part(String label, Atlas.Set shown) {
            this.label = label;
            this.shown = shown;
        }

        /** Whether Atlas draws it; the game's own version keeps its own place. */
        boolean ours() {
            return shown == null || shown.on();
        }

        public boolean moved() {
            return moved;
        }

        void reset() {
            moved = false;
        }

        void room(float left, float right) {
            this.left = left;
            this.right = right;
        }
    }

    static final Part[] ALL = Part.values();
    /** The pieces are being drawn with made up contents, for the screen that moves them. */
    static boolean editing;
    /** Set for one frame when that screen opens, so that nothing slides in from somewhere else. */
    static boolean settle;

    static {
        load();
    }

    private Layout() {
    }

    private static float inside(float at, float size, float all, float before, float after) {
        float most = all - size - after;
        return most < before ? (all - size) * 0.5f : Math.clamp(at, before, most);
    }

    /** Moves what is drawn next to its place. The box is where it would be if nobody had moved it. Ends with a popMatrix. */
    static void push(GuiGraphicsExtractor g, Part p, float x, float y, float w, float h) {
        float tx = 0;
        float ty = 0;
        if (p.moved) {
            tx = inside(p.ax * g.guiWidth() + p.dx - p.ax * w, w, g.guiWidth(), p.left, p.right) - x;
            ty = inside(p.ay * g.guiHeight() + p.dy - p.ay * h, h, g.guiHeight(), 0, 0) - y;
        }
        if (editing && !settle && !Motion.reduced()) {
            tx = p.slideX = near(p.slideX, tx);
            ty = p.slideY = near(p.slideY, ty);
        } else {
            p.slideX = tx;
            p.slideY = ty;
        }
        p.x = x + tx;
        p.y = y + ty;
        p.w = w;
        p.h = h;
        g.pose().pushMatrix();
        if (tx != 0 || ty != 0) {
            g.pose().translate(tx, ty);
        }
    }

    private static float near(float from, float to) {
        float v = Motion.ease(from, to, 30);
        return Math.abs(v - to) < 0.05f ? to : v;
    }

    /** For the pieces that sink below the picture while a screen is open: a moved one folds up on the spot instead. */
    static void push(GuiGraphicsExtractor g, Part p, float x, float y, float w, float h, float sunk, float out) {
        push(g, p, x, y, w, h);
        if (p.moved && sunk != 0) {
            float s = Math.clamp(out, 0.02f, 1.0f);
            float cx = x + w * 0.5f;
            float cy = y + h * 0.5f;
            g.pose().translate(cx, cy);
            g.pose().scale(s, s);
            g.pose().translate(-cx, -cy - sunk);
        }
    }

    /** Puts a piece at a place on the screen and ties it to what it is closest to. */
    static void put(Part p, float x, float y, float width, float height) {
        x = inside(x, p.w, width, p.left, p.right);
        y = inside(y, p.h, height, 0, 0);
        p.ax = side(x + p.w * 0.5f, width);
        p.ay = side(y + p.h * 0.5f, height);
        p.dx = x + p.ax * p.w - p.ax * width;
        p.dy = y + p.ay * p.h - p.ay * height;
        p.moved = true;
    }

    private static float side(float middle, float all) {
        return middle < all / 3 ? 0 : middle > all * 2 / 3 ? 1 : 0.5f;
    }

    // ---- keeping -----------------------------------------------------------------------------------------------------

    /** All places as numbers, to go back to. */
    static float[] copy() {
        float[] all = new float[ALL.length * 5];
        for (Part p : ALL) {
            int i = p.ordinal() * 5;
            all[i] = p.moved ? 1 : 0;
            all[i + 1] = p.ax;
            all[i + 2] = p.ay;
            all[i + 3] = p.dx;
            all[i + 4] = p.dy;
        }
        return all;
    }

    static void paste(float[] all) {
        for (Part p : ALL) {
            int i = p.ordinal() * 5;
            p.moved = all[i] != 0;
            p.ax = all[i + 1];
            p.ay = all[i + 2];
            p.dx = all[i + 3];
            p.dy = all[i + 4];
        }
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("atlas-hud.properties");
    }

    private static void load() {
        Properties t = new Properties();
        try (Reader r = Files.newBufferedReader(file())) {
            t.load(r);
        } catch (Exception e) {
            return; // nothing moved yet
        }
        for (Part p : ALL) {
            String v = t.getProperty(p.name().toLowerCase(Locale.ROOT));
            if (v == null) {
                continue;
            }
            try {
                String[] n = v.split(",");
                float ax = Math.clamp(Float.parseFloat(n[0].trim()), 0, 1);
                float ay = Math.clamp(Float.parseFloat(n[1].trim()), 0, 1);
                float dx = Float.parseFloat(n[2].trim());
                float dy = Float.parseFloat(n[3].trim());
                if (Float.isFinite(ax + ay + dx + dy)) {
                    p.ax = ax;
                    p.ay = ay;
                    p.dx = dx;
                    p.dy = dy;
                    p.moved = true;
                }
            } catch (RuntimeException e) {
                // a damaged line: that piece stays where it was made for
            }
        }
    }

    static void save() {
        Properties t = new Properties();
        for (Part p : ALL) {
            if (p.moved) {
                t.setProperty(p.name().toLowerCase(Locale.ROOT), p.ax + "," + p.ay + "," + p.dx + "," + p.dy);
            }
        }
        try (Writer w = Files.newBufferedWriter(file())) {
            t.store(w, "Atlas: anchor x, anchor y, distance x, distance y");
        } catch (Exception e) {
            System.err.println("[atlas] places on the screen not saved: " + e);
        }
    }
}
