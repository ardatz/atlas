package atlas;

import atlas.stage.Stage;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** The step from the menu world into the game: the last picture breaks into blocks, or a portal opens from its middle. */
public final class Shards {
    private static final float LENGTH = 0.95f;
    /** Real time after which nothing of it may be left, however slowly frames come. */
    private static final float LIMIT = 1.5f;

    private static final float OPENING = 0.85f;

    private static boolean on;
    private static boolean iris;
    private static long asked;
    /** When its first frame was drawn; 0 before that. */
    private static long start;

    private Shards() {
    }

    /** Only if the menu world was on the screen just now: an older picture has nothing to do with what is being left. */
    public static void go(boolean portal) {
        iris = portal;
        on = !Motion.reduced() && Stage.fresh();
        asked = System.nanoTime();
        start = 0;
    }

    public static void draw(GuiGraphicsExtractor g) {
        if (!on) {
            return;
        }
        long now = System.nanoTime();
        if (start == 0) {
            start = now;
        }
        float t = (now - start) / 1.0e9f / (iris ? OPENING : LENGTH);
        if (t >= 1 || (now - asked) / 1.0e9f > LIMIT) {
            on = false;
            return;
        }
        if (iris) {
            Stage.iris(g, t);
        } else {
            Stage.shards(g, t);
        }
    }
}
