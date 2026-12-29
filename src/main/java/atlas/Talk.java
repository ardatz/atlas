package atlas;

import net.minecraft.client.gui.Font;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** Chat that rises line by line, and the moment of dying. */
public final class Talk {
    private static float lift;
    private static float opened;
    private static long seen;

    private Talk() {
    }

    public static boolean on() {
        return !Atlas.off() && Atlas.Set.CHAT.on();
    }

    /** So many lines have just been added at the bottom. */
    public static void said(int lines) {
        if (!Motion.reduced()) {
            lift = Math.min(40, lift + lines * 9);
        }
    }

    /** Moves the lines to their place; the caller has already saved the pose. */
    public static void place(GuiGraphicsExtractor g, float w, float lines) {
        // the place is that of the closed chat; the open one grows upwards from the same line, and gives way only at the top
        float h = net.minecraft.client.gui.components.ChatComponent.getHeight(Minecraft.getInstance().options.chatHeightUnfocused().get());
        Layout.push(g, Layout.Part.CHAT, 0, g.guiHeight() - 40 - h, w, h);
        g.pose().popMatrix();
        shiftX = Layout.Part.CHAT.x;
        shiftY = Layout.Part.CHAT.y - (g.guiHeight() - 40 - h);
        if (Layout.Part.CHAT.moved()) {
            float bottom = Layout.Part.CHAT.y + h;
            shiftY += Math.max(0, Math.min(lines + 2, g.guiHeight() - 40) - bottom);
        }
        g.pose().translate(shiftX, shiftY);
    }

    private static float shiftX;
    private static float shiftY;

    public static float shiftX() {
        return on() ? shiftX : 0;
    }

    public static float shiftY() {
        return on() ? shiftY : 0;
    }

    /** A few made up lines, for the screen that moves them. */
    static void sample(GuiGraphicsExtractor g) {
        var o = Minecraft.getInstance().options;
        float s = o.chatScale().get().floatValue();
        float w = net.minecraft.client.gui.components.ChatComponent.getWidth(o.chatWidth().get()) + 8 * s;
        float h = net.minecraft.client.gui.components.ChatComponent.getHeight(o.chatHeightUnfocused().get());
        float bottom = g.guiHeight() - 40;
        Layout.push(g, Layout.Part.CHAT, 0, bottom - h, w, h);
        String[] lines = {"<Steve> ", "<Alex> ", "<Steve> "};
        String[] words = {AtlasLang.t("Şatonun çatısı bitti"), AtlasLang.t("Geliyorum, meşale getir"), AtlasLang.t("Köprünün orada bekle")};
        for (int i = 0; i < 3; i++) {
            float y = bottom - (3 - i) * 9 * s;
            line(g, 0, y, w, y + 9 * s, 0x80000000);
            Type.draw(g, lines[i] + words[i], 4 * s, y + s, s, Paints.TEXT);
        }
        g.pose().popMatrix();
    }

    public static float lift() {
        lift = Motion.ease(lift, 0, 13);
        return lift < 0.05f ? 0 : lift;
    }

    /** What one line stands on. */
    public static void line(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1, int color) {
        float a = (color >>> 24) / 255.0f;
        Mesh m = Mesh.ink();
        float mid = x0 + (x1 - x0) * 0.45f;
        m.rect(x0, y0, mid, y1, Slab.alpha(0xFF10131B, a * 1.25f));
        m.across(mid, y0, x1, y1, Slab.alpha(0xFF10131B, a * 1.25f), 0);
        m.rect(x0, y0, x0 + 1.4f, y1, Slab.alpha(Paints.WARM, a * 1.6f));
        m.draw(g);
    }

    /** The groove you write in. */
    public static void input(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1) {
        long f = Motion.frameId();
        if (f - seen > 5) {
            opened = Motion.time();
        }
        seen = f;
        float t = Motion.reduced() ? 1 : Motion.outBack((Motion.time() - opened) / 0.26f);
        float w = (x1 - x0) * Math.min(1, t);
        Slab.draw(g, Mats.TILES, x0, y0 - 1, w, y1 - y0 + 3, 12, 0.5f, 1, 1);
        Mesh m = Mesh.ink();
        m.rect(x0 + 1, y0, x0 + w - 1, y1, 0xC80A0C12);
        m.across(x0, y0 - 1, x0 + w * 0.5f, y0, Paints.WARM, 0);
        m.glow(x0 + w * 0.02f, y0, 14, 0x40FFC65A);
        m.draw(g);
    }

    public static void hint(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1) {
        Mesh m = Mesh.ink();
        m.rect(x0, y0, x1, y1, 0xEE141822);
        m.rect(x0, y0, x1, y0 + 0.4f, 0x28FFFFFF);
        m.rect(x0 - 1.4f, y0, x0, y1, Paints.WARM);
        m.draw(g);
    }

    // ---- the end of a life -------------------------------------------------------------------------------------------

    private static float fell;
    private static long dead;

    private static float since() {
        long f = Motion.frameId();
        if (f - dead > 20) {
            fell = Motion.time();
            Sfx.shatter();
        }
        dead = f;
        return Motion.reduced() ? 9 : Motion.time() - fell;
    }

    /** The dark closes in from the edges and the last light is red. */
    public static void dusk(GuiGraphicsExtractor g, float w, float h) {
        float age = since();
        float in = Motion.outCubic(age / 1.3f);
        float beat = (float) Math.pow(Math.max(0, Math.sin(Motion.wave() * 2.2f)), 6) * Motion.idle() * Math.max(0.15f, 1 - age * 0.12f);
        Mesh m = Mesh.ink();
        m.gradient(0, 0, w, h, Slab.alpha(0xFF10060C, 0.45f * in), Slab.alpha(0xFF38060C, 0.72f * in));
        float rx = w * (0.55f - 0.33f * in);
        float ry = h * (0.55f - 0.30f * in);
        int dark = Slab.alpha(0xFF080206, 0.92f * in);
        m.across(0, 0, rx, h, dark, 0);
        m.across(w - rx, 0, w, h, 0, dark);
        m.gradient(0, 0, w, ry, dark, 0);
        m.gradient(0, h - ry, w, h, 0, dark);
        m.glow(w * 0.5f, h * 0.42f, h * (0.5f + beat * 0.06f), Slab.alpha(0xFFFF2A20, (0.16f + beat * 0.12f) * in));
        // embers that rise out of the dark
        for (int i = 0; i < 36; i++) {
            float t = (Motion.wave() * (0.05f + Motion.hash(i) * 0.07f) + Motion.hash(i + 50)) % 1;
            float x = Motion.hash(i + 100) * w + (float) Math.sin(t * 9 + i) * 7;
            float s = 0.8f + Motion.hash(i + 150) * 1.4f;
            m.rect(x, h * (1 - t), x + s, h * (1 - t) + s, Slab.alpha(0xFFFF7A3A, (1 - t) * 0.8f * in * (Motion.idle() > 0 ? 1 : 0)));
        }
        m.draw(g);
    }

    /** The words fall like stones, one letter after another; a heart lies broken above them. */
    public static void death(GuiGraphicsExtractor g, Font font, float w, float h, Component title, Component cause, Component score) {
        float age = since();
        float cx = w * 0.5f;
        String s = title.getString();
        float scale = Math.min(3.2f, (w - 40) / Math.max(1, Type.heavyWidth(s, 1)));
        float x = cx - Type.heavyWidth(s, scale) * 0.5f;
        for (int i = 0; i < s.length(); ) {
            int cp = s.codePointAt(i);
            String c = new String(Character.toChars(cp));
            float t = Motion.clamp01((age - 0.15f - i * 0.045f) / 0.32f);
            if (t > 0) {
                float drop = Motion.reduced() ? 0 : (1 - t * t) * -60;
                float settle = t >= 1 ? (float) (Math.exp(-(age - 0.47f - i * 0.045f) * 9) * Math.sin((age - 0.47f - i * 0.045f) * 34)) * 2.4f : 0;
                Type.heavy(g, c, x + 1.5f, 42 + drop + settle + 2, scale, Slab.alpha(0xFF200406, t));
                Type.heavy(g, c, x, 42 + drop + settle, scale, Slab.alpha(Slab.mix(0xFFFF5A4A, 0xFFFFEDE6, Motion.clamp01(age * 0.9f - 0.4f)), t));
            }
            x += Type.heavyWidth(c, scale);
            i += c.length();
        }
        float a = Motion.smooth((age - 0.7f) / 0.4f);
        if (a > 0.02f) {
            float split = Motion.outBack((age - 0.6f) / 0.5f) * 3.2f;
            Mesh m = Mesh.ink();
            Icons.heart(m, cx - split, 26, 20, -0.25f, 0.5f, Slab.alpha(0xFFE0303A, a));
            m.draw(g);
            if (cause != null) {
                g.centeredText(font, cause, (int) cx, 85, Slab.alpha(0xFFFFFFFF, a));
            }
            g.centeredText(font, score, (int) cx, 100, Slab.alpha(0xFFE7D9D4, Motion.smooth((age - 0.95f) / 0.4f) * 0.98f + 0.02f));
        }
    }
}
