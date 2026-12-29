package atlas;

import atlas.stage.Stage;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** The step from the menu world into the game: the last picture breaks into blocks that fall away from the view. */
public final class Shards {
    private static float start = -10;

    private Shards() {
    }

    public static void go() {
        start = Motion.reduced() ? -10 : Motion.time();
    }

    public static void draw(GuiGraphicsExtractor g) {
        float t = (Motion.time() - start) / 0.95f;
        if (t >= 1 || start < 0) {
            return;
        }
        Stage.shards(g, Math.max(0, t));
    }
}
