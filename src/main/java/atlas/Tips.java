package atlas;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;

import java.util.List;

/** Tooltips grow out of the pointer and swing a little with it. */
public final class Tips {
    private static int shown;
    private static long frame;
    private static float born;
    private static float lastX;
    private static final Motion.Spring SWING = new Motion.Spring(0, 200, 14);

    private Tips() {
    }

    /** Pushes a pose; the caller pops it. */
    public static void begin(GuiGraphicsExtractor g, Font font, List<ClientTooltipComponent> lines, int x, int y) {
        g.pose().pushMatrix();
        if (Atlas.off() || Motion.reduced()) {
            return;
        }
        int key = lines.size();
        for (int i = 0; i < lines.size(); i++) {
            key = key * 31 + lines.get(i).getWidth(font);
        }
        long f = Motion.frameId();
        if (key != shown || f - frame > 2) {
            shown = key;
            born = Motion.time();
            SWING.snap(0);
            lastX = x;
        }
        frame = f;
        float t = Motion.outBack((Motion.time() - born) / 0.18f);
        float swing = SWING.to(Math.clamp((x - lastX) * 0.02f, -0.08f, 0.08f));
        lastX = x;
        g.pose().translate(x, y);
        g.pose().rotate(swing);
        g.pose().scale(0.7f + 0.3f * t, 0.45f + 0.55f * t);
        g.pose().translate(-x, -y);
    }
}
