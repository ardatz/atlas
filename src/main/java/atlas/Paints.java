package atlas;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;

/** How the controls that exist on every screen look: buttons, switches, sliders, text fields, scrollbars. */
public final class Paints {
    public static final int WARM = 0xFFFFC65A;
    public static final int TEXT = 0xFFF4F1EA;
    public static final int SOFT = 0xFFB9BCC8;
    public static final int COOL = 0xFF6FE3FF;

    private Paints() {
    }

    public static Feel feel(AbstractWidget w) {
        return ((Feel.Has) w).atlas$feel();
    }

    /** Steps the feeling of a widget and moves the pose with it. Always followed by {@link #end}. */
    public static Feel begin(GuiGraphicsExtractor g, AbstractWidget w) {
        Feel f = feel(w);
        f.step(w.getX(), w.getY(), w.isHovered() || w.isFocused() && w.isActive() && !(w instanceof net.minecraft.client.gui.components.EditBox), w.isActive());
        g.pose().pushMatrix();
        g.pose().translate(0, f.press.value * 1.6f - f.hover.value * 1.3f);
        return f;
    }

    public static void end(GuiGraphicsExtractor g) {
        g.pose().popMatrix();
    }

    public static void button(GuiGraphicsExtractor g, Feel f, float x, float y, float w, float h, boolean active, float alpha) {
        float hover = f.hover.value;
        float shade = active ? 0.62f + hover * 0.24f - f.press.value * 0.15f : 0.34f;
        float depth = active ? 13 + hover * 7 - f.press.value * 10 : 5;
        Slab.draw(g, Mats.PANEL, x, y, w, h, depth, shade, f.build(), alpha);
        if (hover > 0.01f && alpha > 0.1f) {
            Mesh m = Mesh.ink();
            float half = w * 0.5f * Math.min(1.0f, hover);
            float c = x + w * 0.5f;
            m.rect(c - half, y + h - 1.5f, c + half, y + h, Slab.alpha(WARM, alpha * hover));
            m.gradient(c - half, y + h * 0.35f, c + half, y + h - 1.5f, 0, Slab.alpha(WARM, alpha * hover * 0.22f));
            m.draw(g);
        }
    }

    /** A lamp that lights when a setting is on. */
    public static void lamp(GuiGraphicsExtractor g, Feel f, float cx, float cy, float size, boolean on, float alpha) {
        if (!f.valued) {
            f.valued = true;
            f.value.snap(on ? 1 : 0);
        }
        float v = f.value.to(on ? 1 : 0);
        float turn = 0.6f + v * (float) Math.PI * 0.5f + f.hover.value * 0.3f;
        if (v > 0.05f) {
            Mesh m = Mesh.ink();
            m.glow(cx, cy, size * 1.7f, Slab.alpha(0xFFFFB648, 0.55f * Math.min(1, v) * alpha));
            m.draw(g);
        }
        Mats mat = v > 0.5f ? Mats.LAMP : Mats.LAMP_OFF;
        Slab.cube(g, mat, mat, cx, cy, size, turn, 0.5f, 0.7f + v * 0.6f, alpha);
    }

    /** A groove with lamps along the bottom, and a block that rolls through it. */
    public static void slider(GuiGraphicsExtractor g, Feel f, float x, float y, float w, float h, float value, boolean active, float alpha) {
        if (!f.valued) {
            f.valued = true;
            f.value.snap(0);
        }
        float v = f.value.to(value);
        float hover = f.hover.value;
        Slab.draw(g, Mats.TILES, x, y, w, h, 6, active ? 0.40f + hover * 0.08f : 0.26f, f.build(), alpha);
        float a = alpha * f.content();
        if (a < 0.02f) {
            return;
        }
        float size = Math.min(12.0f, h * 0.62f);
        float left = x + 3;
        float right = x + w - 3;
        float at = left + size * 0.5f + (right - left - size) * Math.clamp(v, -0.02f, 1.02f);
        float bar = y + h - 5;
        Mesh m = Mesh.ink();
        int cells = Math.max(4, (int) ((right - left) / 6));
        float cw = (right - left) / cells;
        for (int i = 0; i < cells; i++) {
            float c0 = left + i * cw;
            float lit = Motion.clamp01((at - c0) / cw);
            int off = 0xFF16181F;
            int on = Slab.mix(0xFFB8611E, 0xFFFFD98A, i / (float) cells);
            m.rect(c0 + 0.5f, bar, c0 + cw - 0.5f, bar + 2.6f, Slab.alpha(Slab.mix(off, active ? on : 0xFF50535E, lit), a));
        }
        if (active) {
            m.across(left, bar - 6, at, bar, 0, Slab.alpha(0xFFFFA030, a * (0.16f + hover * 0.14f)));
            m.glow(at, bar - 1, 13 + hover * 6, Slab.alpha(0xFFFFA030, a * (0.28f + hover * 0.25f)));
        }
        m.draw(g);
        float roll = (at - left) / size * 1.5708f;
        Slab.cube(g, Mats.HONEY, Mats.HONEY, at, bar - size * 0.32f - hover * 0.8f, size * (0.80f + hover * 0.12f), roll, 0.42f,
                active ? 0.95f + hover * 0.25f : 0.45f, a);
    }

    /** A cut into the stone where text is written. */
    public static void field(GuiGraphicsExtractor g, Feel f, float x, float y, float w, float h, boolean focused, boolean active) {
        float on = f.value.to(focused ? 1 : 0);
        float b = f.build();
        Mesh m = Mesh.ink();
        float grow = Motion.outCubic(b);
        float c = x + w * 0.5f;
        float x0 = c - w * 0.5f * grow;
        float x1 = c + w * 0.5f * grow;
        m.rect(x0 - 1, y - 1, x1 + 1, y + h + 1, 0xE0050609);
        m.gradient(x0, y, x1, y + h, 0xF00B0D12, Slab.mix(0xF0171A22, 0xF02A2118, Motion.clamp01(on)));
        m.gradient(x0, y, x1, y + 5, 0xA0000000, 0);
        m.rect(x0, y + h, x1, y + h + 1, 0x40FFFFFF);
        float half = w * 0.5f * Motion.clamp01(on);
        if (half > 0.5f) {
            m.rect(c - half, y + h - 1.4f, c + half, y + h, WARM);
            m.gradient(c - half, y + h - 9, c + half, y + h - 1.4f, 0, 0x50FFB040);
        } else if (f.hover.value > 0.02f && active) {
            float hh = w * 0.5f * f.hover.value;
            m.rect(c - hh, y + h - 1, c + hh, y + h, 0x90B9BCC8);
        }
        m.draw(g);
    }

    /** A column with a sliding block. */
    public static void scrollbar(GuiGraphicsExtractor g, float x, float y, float w, float h, float thumbY, float thumbH, boolean hot) {
        Mesh m = Mesh.ink();
        float c = x + w * 0.5f;
        m.rect(c - 1, y, c + 1, y + h, 0x80050609);
        m.rect(c - 0.33f, y, c + 0.33f, y + h, 0x30FFFFFF);
        m.draw(g);
        Slab.draw(g, hot ? Mats.COPPER : Mats.PANEL, x + (hot ? 0 : 1), thumbY, w - (hot ? 0 : 2), thumbH, 8, hot ? 1.0f : 0.9f, 1, 1);
        Mesh grip = Mesh.ink();
        for (int i = -1; i <= 1; i++) {
            grip.rect(x + 2, thumbY + thumbH * 0.5f + i * 2.4f, x + w - 2, thumbY + thumbH * 0.5f + i * 2.4f + 0.8f, 0x90000000);
        }
        grip.draw(g);
    }
}
