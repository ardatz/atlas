package atlas;

import atlas.Layout.Part;
import atlas.stage.Place;
import atlas.stage.Stage;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** The game screen taken apart: every piece hangs in a frame and can be carried somewhere else. */
public final class HudEditor extends Room {
    public static final KeyMapping KEY = new KeyMapping("key.atlas.layout", InputConstants.Type.KEYBOARD,
            InputConstants.KEY_H, KeyMapping.Category.MISC);
    private static final float PULL = 5;
    private static final float NONE = Float.NaN;
    private static boolean snap = true;

    private final float[] before = Layout.copy();
    private final Motion.Spring[] lift = new Motion.Spring[Layout.ALL.length];
    private final float[][] tags = new float[Layout.ALL.length][4];
    private Part held;
    private Part over;
    private Part chosen;
    private float grabX;
    private float grabY;
    private float lineX = NONE;
    private float lineY = NONE;
    private boolean saved;
    private boolean first = true;
    // the bar with the buttons can be pushed aside as well
    private float barX;
    private float barY;
    private boolean barHeld;

    public HudEditor(Screen parent) {
        super(Component.literal(AtlasLang.t("Ekran düzeni")), parent);
        Play.forget();
        for (int i = 0; i < lift.length; i++) {
            lift[i] = new Motion.Spring(0, 380, 24);
        }
    }

    @Override
    protected Place place() {
        return Place.ANVIL;
    }

    // ---- the bar -------------------------------------------------------------------------------------------------------

    private int button() {
        return Math.min(92, (width - 40) / 4);
    }

    private int barWidth() {
        return button() * 4 + 12;
    }

    private int barLeft() {
        return Math.clamp(Math.round((width - barWidth()) * 0.5f + barX), 6, Math.max(6, width - barWidth() - 6));
    }

    private int barTop() {
        return Math.clamp(Math.round(height * 0.61f + barY), 6, Math.max(6, height - 54));
    }

    @Override
    protected void init() {
        int w = button();
        int x = barLeft();
        int y = barTop() + 20;
        Object[][] all = {
                {Mats.EMERALD, AtlasLang.t("Kaydet"), (Runnable) this::keep},
                {Mats.REDSTONE, CommonComponents.GUI_CANCEL.getString(), (Runnable) this::onClose},
                {Mats.TNT, AtlasLang.t("Hepsini sıfırla"), (Runnable) this::resetAll},
                {snap ? Mats.LODESTONE : Mats.STONE, AtlasLang.t(snap ? "Hizalama: açık" : "Hizalama: kapalı"), (Runnable) () -> {
                    snap = !snap;
                    rebuildWidgets();
                }}};
        for (Object[] b : all) {
            Choice c = new Choice(x, y, w, 22, Choice.Look.PLATE, (Mats) b[0], (Mats) b[0], (String) b[1], "", (Runnable) b[2]);
            c.textScale = 0.9f;
            addRenderableWidget(c);
            x += w + 4;
        }
    }

    private boolean onBar(double x, double y) {
        return x >= barLeft() - 6 && x <= barLeft() + barWidth() + 6 && y >= barTop() - 4 && y <= barTop() + 48;
    }

    private void keep() {
        saved = true;
        Layout.save();
        Sfx.chime(1.2f);
        minecraft.gui.setScreen(parent);
    }

    private void resetAll() {
        for (Part p : Layout.ALL) {
            p.reset();
        }
        Sfx.piston(false);
    }

    private void reset(Part p) {
        if (p.moved()) {
            p.reset();
            Sfx.piston(false);
        }
    }

    @Override
    public void removed() {
        if (!saved) {
            Layout.paste(before);
        }
        super.removed();
    }

    // ---- carrying ------------------------------------------------------------------------------------------------------

    private static boolean shown(Part p) {
        return p.ours() && p.w > 0;
    }

    /** The smallest piece under the pointer, so that a large one never covers what lies on it. */
    private Part at(double x, double y) {
        Part best = null;
        float size = Float.MAX_VALUE;
        for (Part p : Layout.ALL) {
            if (!shown(p)) {
                continue;
            }
            float px = Math.max(2, (10 - p.w) / 2);
            float py = Math.max(2, (10 - p.h) / 2);
            boolean in = x >= p.x - px && x <= p.x + p.w + px && y >= p.y - py && y <= p.y + p.h + py;
            float[] t = tags[p.ordinal()];
            boolean name = x >= t[0] && x <= t[2] && y >= t[1] && y <= t[3];
            if ((in || name) && p.w * p.h < size) {
                size = p.w * p.h;
                best = p;
            }
        }
        return best;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
        if (super.mouseClicked(e, twice)) {
            return true;
        }
        if (onBar(e.x(), e.y())) {
            barHeld = e.button() == InputConstants.MOUSE_BUTTON_LEFT;
            grabX = (float) e.x() - barX;
            grabY = (float) e.y() - barY;
            return true;
        }
        Part p = at(e.x(), e.y());
        chosen = p;
        if (p == null) {
            return false;
        }
        if (e.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
            reset(p);
        } else {
            held = p;
            grabX = (float) e.x() - p.x;
            grabY = (float) e.y() - p.y;
            Sfx.grab();
        }
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (barHeld) {
            barX = (float) e.x() - grabX;
            barY = (float) e.y() - grabY;
            int x = barLeft();
            for (var w : children()) {
                if (w instanceof Choice c) {
                    c.setPosition(x, barTop() + 20);
                    x += button() + 4;
                }
            }
            return true;
        }
        if (held == null) {
            return super.mouseDragged(e, dx, dy);
        }
        carry((float) e.x() - grabX, (float) e.y() - grabY, snap && !e.hasShiftDown());
        return true;
    }

    private void carry(float x, float y, boolean pull) {
        float wasX = lineX;
        float wasY = lineY;
        lineX = NONE;
        lineY = NONE;
        if (pull) {
            float best = PULL;
            for (int i = -1; i < Layout.ALL.length; i++) {
                Part o = i < 0 ? null : Layout.ALL[i];
                if (o != null && (o == held || !shown(o))) {
                    continue;
                }
                float a = o == null ? 0 : o.x;
                float b = o == null ? width : o.x + o.w;
                for (int k = 0; k < 5; k++) {
                    float line = k < 2 ? a : k == 2 ? (a + b) * 0.5f : b;
                    float mine = k == 0 || k == 3 ? 0 : k == 2 ? held.w * 0.5f : held.w;
                    float off = Math.abs(x + mine - line);
                    if (off < best) {
                        best = off;
                        lineX = line;
                        grab = line - mine;
                    }
                }
            }
            if (best < PULL) {
                x = grab;
            }
            best = PULL;
            for (int i = -1; i < Layout.ALL.length; i++) {
                Part o = i < 0 ? null : Layout.ALL[i];
                if (o != null && (o == held || !shown(o))) {
                    continue;
                }
                float a = o == null ? 0 : o.y;
                float b = o == null ? height : o.y + o.h;
                for (int k = 0; k < 5; k++) {
                    float line = k < 2 ? a : k == 2 ? (a + b) * 0.5f : b;
                    float mine = k == 0 || k == 3 ? 0 : k == 2 ? held.h * 0.5f : held.h;
                    float off = Math.abs(y + mine - line);
                    if (off < best) {
                        best = off;
                        lineY = line;
                        grab = line - mine;
                    }
                }
            }
            if (best < PULL) {
                y = grab;
            }
            if (!Float.isNaN(lineX) && lineX != wasX || !Float.isNaN(lineY) && lineY != wasY) {
                Sfx.notch(0.6f);
            }
        }
        Layout.put(held, x, y, width, height);
    }

    private float grab;

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        barHeld = false;
        if (held != null) {
            Debris.chips(Mats.PANEL, held.x + held.w * 0.5f, held.y + held.h, 7);
            Sfx.put();
            held = null;
            lineX = NONE;
            lineY = NONE;
            return true;
        }
        return super.mouseReleased(e);
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (chosen != null && held == null) {
            float step = e.hasShiftDown() ? 10 : 1;
            float dx = e.key() == InputConstants.KEY_LEFT ? -step : e.key() == InputConstants.KEY_RIGHT ? step : 0;
            float dy = e.key() == InputConstants.KEY_UP ? -step : e.key() == InputConstants.KEY_DOWN ? step : 0;
            if (dx != 0 || dy != 0) {
                Layout.put(chosen, chosen.x + dx, chosen.y + dy, width, height);
                Sfx.hover();
                return true;
            }
            if (e.key() == InputConstants.KEY_DELETE || e.key() == InputConstants.KEY_R) {
                reset(chosen);
                return true;
            }
        }
        return super.keyPressed(e);
    }

    // ---- drawing -------------------------------------------------------------------------------------------------------

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        if (minecraft.level == null) {
            super.extractBackground(g, mouseX, mouseY, a);
            Stage.veil(0.1f, 0.25f);
            return;
        }
        super.extractBackground(g, mouseX, mouseY, a);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        float in = Motion.outCubic(in(0, 0.35f));
        grid(g, in);
        Layout.editing = true;
        Layout.settle = first;
        first = false;
        try {
            Play.sample(g);
        } finally {
            Layout.editing = false;
            Layout.settle = false;
        }
        Part now = held != null ? held : barHeld || onBar(mouseX, mouseY) ? null : at(mouseX, mouseY);
        if (now != over) {
            over = now;
            if (now != null) {
                Sfx.hover();
            }
        }
        g.nextStratum();
        frames(g, in);
        g.nextStratum();
        bar(g, in);
        super.extractRenderState(g, mouseX, mouseY, a);
    }

    private void grid(GuiGraphicsExtractor g, float in) {
        Mesh m = Mesh.ink();
        float strong = held != null ? 0.16f : 0.07f;
        int c = Slab.alpha(0xFFFFFFFF, strong * in);
        for (float x = width * 0.5f % 20; x < width; x += 20) {
            m.rect(x - 0.17f, height * 0.5f * (1 - in), x + 0.17f, height * (0.5f + 0.5f * in), c);
        }
        for (float y = height * 0.5f % 20; y < height; y += 20) {
            m.rect(width * 0.5f * (1 - in), y - 0.17f, width * (0.5f + 0.5f * in), y + 0.17f, c);
        }
        m.draw(g);
    }

    private void frames(GuiGraphicsExtractor g, float in) {
        Mesh m = Mesh.ink();
        if (!Float.isNaN(lineX)) {
            m.rect(lineX - 0.34f, 0, lineX + 0.34f, height, Paints.WARM);
            m.glow(lineX, held.y + held.h * 0.5f, 12, 0x60FFC65A);
        }
        if (!Float.isNaN(lineY)) {
            m.rect(0, lineY - 0.34f, width, lineY + 0.34f, Paints.WARM);
            m.glow(held.x + held.w * 0.5f, lineY, 12, 0x60FFC65A);
        }
        for (Part p : Layout.ALL) {
            float v = lift[p.ordinal()].to(p == held ? 1 : p == over || p == chosen ? 0.6f : 0);
            if (!shown(p)) {
                continue;
            }
            float o = 1.5f + v * 2 + (1 - in) * 14;
            float x0 = p.x - o;
            float y0 = p.y - o;
            float x1 = p.x + p.w + o;
            float y1 = p.y + p.h + o;
            int c = Slab.alpha(Slab.mix(p.moved() ? Paints.COOL : 0xFFE4E8F2, Paints.WARM, Motion.clamp01(v * 1.7f)), in);
            m.rect(x0, y0, x1, y1, Slab.alpha(c, 0.05f + 0.12f * Math.max(0, v)));
            float t = 0.34f;
            int thin = Slab.alpha(c, 0.4f);
            m.rect(x0, y0 - t, x1, y0 + t, thin);
            m.rect(x0, y1 - t, x1, y1 + t, thin);
            m.rect(x0 - t, y0, x0 + t, y1, thin);
            m.rect(x1 - t, y0, x1 + t, y1, thin);
            float l = Math.min(5 + v * 3, Math.min(p.w, p.h) * 0.45f + o);
            t = 0.67f;
            m.rect(x0 - t, y0 - t, x0 + l, y0 + t, c);
            m.rect(x0 - t, y0 - t, x0 + t, y0 + l, c);
            m.rect(x1 - l, y0 - t, x1 + t, y0 + t, c);
            m.rect(x1 - t, y0 - t, x1 + t, y0 + l, c);
            m.rect(x0 - t, y1 - t, x0 + l, y1 + t, c);
            m.rect(x0 - t, y1 - l, x0 + t, y1 + t, c);
            m.rect(x1 - l, y1 - t, x1 + t, y1 + t, c);
            m.rect(x1 - t, y1 - l, x1 + t, y1 + t, c);
        }
        names(m);
        m.draw(g);
        for (Part p : Layout.ALL) {
            if (shown(p)) {
                float[] t = tags[p.ordinal()];
                boolean lit = p == held || p == over || p == chosen;
                Type.draw(g, AtlasLang.t(p.label), t[0] + 2.5f, t[1] + 1.2f, 0.7f, Slab.alpha(lit ? 0xFF17130A : p.moved() ? Paints.COOL : Paints.TEXT, in));
            }
        }
    }

    /** A name goes to the first side of its frame where it covers neither another piece nor another name. */
    private void names(Mesh m) {
        for (Part p : Layout.ALL) {
            if (!shown(p)) {
                continue;
            }
            float w = Type.width(AtlasLang.t(p.label), 0.7f) + 5;
            float h = 8;
            float[] t = tags[p.ordinal()];
            float worst = Float.MAX_VALUE;
            for (int n = 0; n < 12; n++) {
                int k = n < 8 ? n : n - 8;
                float far = n < 8 ? 0 : k < 2 ? -9 : 9; // the second row out
                float x = k == 0 || k == 2 || k == 6 ? p.x - 1.5f : k == 1 || k == 3 || k == 7 ? p.x + p.w + 1.5f - w : k == 4 ? p.x + p.w + 3 : p.x - 3 - w;
                float y = k < 2 ? p.y - 2 - h : k < 4 ? p.y + p.h + 2 : k < 6 ? p.y + p.h * 0.5f - h * 0.5f : p.y;
                y += far;
                float bad = n * 0.1f + 1.5f * shared(x, y, w, h, p.x, p.y, p.w, p.h);
                if (x < 1 || y < 1 || x + w > width - 1 || y + h > height - 1) {
                    bad += 1000;
                }
                for (Part o : Layout.ALL) {
                    if (o != p && shown(o)) {
                        bad += shared(x, y, w, h, o.x, o.y, o.w, o.h);
                        if (o.ordinal() < p.ordinal()) {
                            float[] q = tags[o.ordinal()];
                            bad += 4 * shared(x, y, w, h, q[0], q[1], q[2] - q[0], q[3] - q[1]);
                        }
                    }
                }
                if (bad < worst) {
                    worst = bad;
                    t[0] = Math.clamp(x, 1, Math.max(1, width - 1 - w));
                    t[1] = Math.clamp(y, 1, height - 1 - h);
                    t[2] = t[0] + w;
                    t[3] = t[1] + h;
                }
            }
            boolean lit = p == held || p == over || p == chosen;
            m.rect(t[0], t[1], t[2], t[3], lit ? Paints.WARM : 0xD0101319);
        }
    }

    private static float shared(float ax, float ay, float aw, float ah, float bx, float by, float bw, float bh) {
        float x = Math.min(ax + aw, bx + bw) - Math.max(ax, bx);
        float y = Math.min(ay + ah, by + bh) - Math.max(ay, by);
        return x > 0 && y > 0 ? x * y : 0;
    }

    private void bar(GuiGraphicsExtractor g, float in) {
        float x = barLeft() - 6;
        float y = barTop() - 4;
        float w = barWidth() + 12;
        Slab.draw(g, Mats.PANEL, x, y, w, 52, 31, 0.5f, 1, 0.94f * in);
        Mesh m = Mesh.ink();
        m.across(x, y, x + w * 0.5f, y + 1, Slab.alpha(Paints.WARM, in), 0);
        for (int i = 0; i < 6; i++) { // something to hold it by
            m.rect(x + w - 16 + i % 3 * 4, y + 5 + i / 3 * 4, x + w - 14 + i % 3 * 4, y + 7 + i / 3 * 4, 0x90FFFFFF);
        }
        m.draw(g);
        Type.heavy(g, title.getString(), x + 7, y + 6, 1.05f, Slab.alpha(Paints.TEXT, in));
        float at = x + 13 + Type.heavyWidth(title.getString(), 1.05f);
        Type.draw(g, Type.fit(AtlasLang.t("Sürükle bırak.  Shift: serbest  Sağ tık: sıfırla  Oklar: ince ayar"), x + w - 20 - at, 0.72f), at, y + 8, 0.72f,
                Slab.alpha(Paints.SOFT, in));
    }
}
