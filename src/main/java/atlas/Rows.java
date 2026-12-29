package atlas;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;

/** Lists: rows rise into place one after another, and one plate slides to whatever is chosen. */
public final class Rows {
    public static final class State {
        float born = -1;
        long seen;
        final Motion.Spring y = new Motion.Spring(0, 420, 32);
        final Motion.Spring h = new Motion.Spring(0, 420, 32);
        boolean placed;
    }

    private Rows() {
    }

    public static void floor(GuiGraphicsExtractor g, AbstractSelectionList<?> list, State s) {
        long f = Motion.frameId();
        if (f - s.seen > 10) {
            s.born = Motion.time();
            s.placed = false;
        }
        s.seen = f;
        // a soft shade behind the rows only, open to the world at both sides
        float x0 = list.getRowLeft() - 14;
        float x1 = list.getRowRight() + 14;
        float y0 = list.getY();
        float y1 = list.getBottom();
        float in = Motion.reduced() ? 1 : Motion.outCubic((Motion.time() - s.born) / 0.35f);
        int c = Slab.alpha(0xFF090B11, 0.52f * in);
        Mesh m = Mesh.ink();
        m.rect(x0, y0, x1, y1, c);
        m.across(x0 - 26, y0, x0, y1, 0, c);
        m.across(x1, y0, x1 + 26, y1, c, 0);
        m.draw(g);
    }

    public static float offset(State s, float y) {
        if (Motion.reduced() || s.born < 0) {
            return 0;
        }
        float t = (Motion.time() - s.born - Math.max(0, y) * 0.0005f) / 0.26f;
        return t >= 1 ? 0 : (1 - Motion.outCubic(t)) * 14;
    }

    public static void chosen(GuiGraphicsExtractor g, State s, float x, float y, float w, float h) {
        if (!s.placed || Math.abs(s.y.value - y) > 400) {
            s.placed = true;
            s.y.snap(y);
            s.h.snap(h);
        }
        float at = s.y.to(y);
        float tall = s.h.to(h);
        Slab.draw(g, Mats.COPPER, x, at, w, tall, 9, 0.55f, 1, 1);
        Mesh m = Mesh.ink();
        m.rect(x + 1, at + 1, x + w - 1, at + tall - 1, 0x9A0B0D13);
        m.rect(x, at, x + 2, at + tall, Paints.WARM);
        m.across(x, at, x + w * 0.6f, at + tall, 0x38FFC65A, 0);
        m.draw(g);
    }
}
