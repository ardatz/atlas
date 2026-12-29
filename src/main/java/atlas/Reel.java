package atlas;

import atlas.stage.Stage;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Things standing in the menu world side by side, one of them in front. Wheel, arrows, dragging and clicks turn the
 * reel; a click on the one in front opens it; typing filters.
 */
public abstract class Reel<T> extends Room {
    protected final List<T> all = new ArrayList<>();
    protected final List<T> shown = new ArrayList<>();
    protected final Motion.Spring turn = new Motion.Spring(0, 90, 17);
    private final Motion.Spring swap = new Motion.Spring(1, 260, 24);
    protected int index;
    protected int hovered = -1;
    protected EditBox search;
    protected final List<Choice> actions = new ArrayList<>();
    private boolean dragging;
    private float dragged;
    private int pressedOn = -1;
    private final float[] at = new float[3];

    protected Reel(Component title, Screen parent) {
        super(title, parent);
    }

    protected abstract String name(T t);

    protected abstract void open(T t);

    /** Puts a thing into the world; {@code offset} is its distance from the front, in places. */
    protected abstract void place(T t, float offset, float hover, float in);

    /** Middle of a thing in the world. */
    protected abstract void centre(float offset, float[] out);

    protected abstract float radius();

    protected abstract void details(GuiGraphicsExtractor g, T t, float cx, float y, float in);

    protected abstract String empty();

    protected abstract void refresh();

    protected T selected() {
        return index >= 0 && index < shown.size() ? shown.get(index) : null;
    }

    @Override
    protected void init() {
        String old = search == null ? "" : search.getValue();
        search = new EditBox(font, width - 176, 16, 160, 18, Component.translatable("gui.selectWorld.search"));
        search.setHint(Component.literal(AtlasLang.t("Ara...")));
        search.setValue(old);
        search.setResponder(s -> filter());
        addRenderableWidget(search);
        actions.clear();
    }

    /** A row of plates along the bottom. */
    protected void plates(Object[]... specs) {
        int n = specs.length;
        int gap = 6;
        int w = Math.min(104, (width - 40 - gap * (n - 1)) / n);
        int x = (width - w * n - gap * (n - 1)) / 2;
        for (Object[] s : specs) {
            Choice c = new Choice(x, height - 38, w, 24, Choice.Look.PLATE, (Mats) s[0], (Mats) s[1], (String) s[2], "", (Runnable) s[3]);
            c.textScale = 1.0f;
            addRenderableWidget(c);
            actions.add(c);
            x += w + gap;
        }
    }

    protected void filter() {
        T keep = selected();
        shown.clear();
        String q = search == null ? "" : fold(search.getValue().trim());
        for (T t : all) {
            if (q.isEmpty() || fold(name(t)).contains(q)) {
                shown.add(t);
            }
        }
        index = Math.max(0, keep == null ? 0 : shown.indexOf(keep));
        refresh();
    }

    private static String fold(String s) {
        return s.toLowerCase(Locale.ROOT).replace('ı', 'i').replace("̇", "");
    }

    protected void select(int i) {
        i = Math.clamp(i, 0, Math.max(0, shown.size() - 1));
        if (i != index) {
            index = i;
            swap.snap(0);
            Sfx.land(0.9f + (i % 5) * 0.08f);
            refresh();
        }
    }

    @Override
    protected void world(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        turn.to(dragging ? index - dragged : index);
        hovered = -1;
        float best = 1;
        boolean free = mouseY > 40 && mouseY < height - 104;
        for (int i = 0; i < shown.size(); i++) {
            float o = i - turn.value;
            if (Math.abs(o) > 6) {
                continue;
            }
            centre(o, at);
            if (free && Stage.project(at[0], at[1], at[2], at)) {
                float d = (float) Math.hypot(at[0] - mouseX, at[1] - mouseY) / (Stage.scaleAt(at[2]) * radius());
                if (d < best) {
                    best = d;
                    hovered = i;
                }
            }
        }
        for (int i = 0; i < shown.size(); i++) {
            float o = i - turn.value;
            if (Math.abs(o) < 7) {
                place(shown.get(i), o, i == hovered ? 1 : 0, in(0.10f + Math.abs(o) * 0.12f, 0.9f));
            }
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        float in = Motion.outCubic(in(0.05f, 0.45f));
        Mesh m = Mesh.ink();
        m.gradient(0, 0, width, 70, Slab.alpha(0xB005070C, in), 0x0005070C);
        m.gradient(0, height - 130, width, height, 0x0005070C, Slab.alpha(0xD805070C, in));
        m.draw(g);
        Type.heavy(g, title.getString(), 18 - (1 - in) * 30, 15, 2.0f, Slab.alpha(Paints.TEXT, in));
        T t = selected();
        float s = swap.to(1);
        float cx = width * 0.5f;
        if (t == null) {
            Type.heavy(g, empty(), cx, height * 0.42f, 1.4f, Slab.alpha(Paints.TEXT, in), 0.5f);
        } else {
            float y = height - 100;
            float k = Motion.clamp01(s) * in;
            String name = Type.fitHeavy(name(t), width * 0.7f, 2.1f);
            Type.heavy(g, name, cx, y - (1 - s) * 10, 2.1f, Slab.alpha(Paints.TEXT, k), 0.5f);
            details(g, t, cx, y + 22, k);
            for (int side = -1; side <= 1; side += 2) {
                if (index + side >= 0 && index + side < shown.size()) {
                    arrow(g, cx + side * (width * 0.40f), height * 0.5f, side, mouseX, mouseY, in);
                }
            }
        }
        // names of the others hang under them
        for (int i = 0; i < shown.size(); i++) {
            float o = i - turn.value;
            if (Math.abs(o) > 3.5f || i == index) {
                continue;
            }
            centre(o, at);
            at[1] -= radius() * 0.95f;
            if (Stage.project(at[0], at[1], at[2], at) && at[1] < height - 104) {
                float f = Motion.clamp01(1.25f - Math.abs(o) * 0.32f) * in * (i == hovered ? 1.0f : 0.75f);
                Type.draw(g, Type.fit(name(shown.get(i)), 110, 1), at[0], at[1], 1.0f, Slab.alpha(i == hovered ? Paints.WARM : Paints.TEXT, f), 0.5f);
            }
        }
        if (hovered >= 0) {
            g.requestCursor(com.mojang.blaze3d.platform.cursor.CursorTypes.POINTING_HAND);
        }
        super.extractRenderState(g, mouseX, mouseY, a);
    }

    private void arrow(GuiGraphicsExtractor g, float x, float y, int side, int mouseX, int mouseY, float a) {
        boolean over = Math.hypot(mouseX - x, mouseY - y) < 18;
        float push = (float) Math.sin(Motion.wave() * 3) * 1.5f * Motion.idle() + (over ? 3 : 0);
        x += side * push;
        Mesh m = Mesh.ink();
        int c = Slab.alpha(over ? Paints.WARM : Paints.TEXT, a * (over ? 1 : 0.7f));
        for (int i = 0; i < 4; i++) { // stairs of blocks
            m.rect(x + side * (i * 4 - 6) - 2, y - 14 + i * 4, x + side * (i * 4 - 6) + 2, y - 10 + i * 4, c);
            m.rect(x + side * (i * 4 - 6) - 2, y + 10 - i * 4, x + side * (i * 4 - 6) + 2, y + 14 - i * 4, c);
        }
        m.draw(g);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
        if (super.mouseClicked(e, twice)) {
            return true;
        }
        setFocused(null);
        search.setFocused(false);
        for (int side = -1; side <= 1; side += 2) {
            if (selected() != null && Math.hypot(e.x() - width * (0.5f + side * 0.40f), e.y() - height * 0.5f) < 18) {
                select(index + side);
                return true;
            }
        }
        pressedOn = hovered;
        dragging = true;
        dragged = 0;
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (dragging) {
            dragged += (float) dx / 150.0f;
            return true;
        }
        return super.mouseDragged(e, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        if (dragging) {
            dragging = false;
            if (Math.abs(dragged) > 0.06f) {
                select(Math.round(index - dragged));
            } else if (pressedOn >= 0 && pressedOn < shown.size()) {
                if (pressedOn == index) {
                    open(shown.get(index));
                } else {
                    select(pressedOn);
                }
            }
            dragged = 0;
            return true;
        }
        return super.mouseReleased(e);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        select(index - (int) Math.signum(sy != 0 ? sy : -sx));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (!search.isFocused() && getFocused() == null || search.isFocused() && (e.isUp() || e.isDown() || e.isConfirmation())) {
            if (e.isLeft() || e.isUp()) {
                select(index - 1);
                return true;
            }
            if (e.isRight() || e.isDown()) {
                select(index + 1);
                return true;
            }
            if (e.isConfirmation() && selected() != null) {
                open(selected());
                return true;
            }
        }
        return super.keyPressed(e);
    }

    @Override
    public boolean charTyped(CharacterEvent e) {
        if (!search.isFocused()) {
            setFocused(search);
            search.setFocused(true);
        }
        return super.charTyped(e);
    }
}
