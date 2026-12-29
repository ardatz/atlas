package atlas;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.LevelLoadingScreen;

/**
 * The last second of a loading screen. The first pictures of a new world cost what no later one does: shaders are
 * built, buffers made. That cannot be split up, so it gets a moment in which nothing moves: when the world has arrived,
 * the loading picture is finished and comes to rest, the first frames of the world are drawn unseen behind it, and
 * only when they come evenly does the picture break and let the player in.
 */
public final class Curtain {
    private static final float REST = 0.45f;
    private static boolean arrived;
    private static long since;
    private static long level;
    private static int even;
    private static long ready;
    private static long before;
    private static boolean done;

    private Curtain() {
    }

    /** A new world is on its way. */
    public static void begin() {
        arrived = false;
        done = false;
        even = 0;
        ready = 0;
        level = System.nanoTime();
    }

    /** The server has said everything it has to say before the player may enter. */
    public static void arrived() {
        if (!arrived) {
            arrived = true;
            since = System.nanoTime();
        }
    }

    private static boolean covering() {
        Minecraft mc = Minecraft.getInstance();
        return !Atlas.off() && mc.level != null && mc.gui.overlay() == null && mc.gui.screen() instanceof LevelLoadingScreen;
    }

    /** Whether the loading picture has everything and is finishing. */
    public static boolean closing() {
        return arrived && covering();
    }

    /** 1 while things move, 0 once the picture is at rest. */
    public static float flow() {
        if (!closing()) {
            return 1;
        }
        float t = (System.nanoTime() - since) / 1.0e9f;
        return 1 - Motion.smooth((t - REST * 0.5f) / (REST * 0.5f));
    }

    /** Whether the world is drawn in this frame, when the game wants to. */
    public static boolean world(boolean wanted) {
        if (!wanted || !covering()) {
            return wanted;
        }
        long now = System.nanoTime();
        // if the word never comes (other servers, other mods), the world is drawn anyway
        return arrived ? now - since > REST * 1.0e9f : now - level > 12_000_000_000L;
    }

    /** Counts frames that came in time. Called once for each frame of the loading screen. */
    public static void frame() {
        long now = System.nanoTime();
        if (arrived && now - since > REST * 1.0e9f) {
            even = now - before < 25_000_000L ? even + 1 : 0;
        }
        before = now;
    }

    /** The game would open the world now; whether it may. Never waits longer than a second and a half. */
    public static boolean open() {
        if (done || !covering()) {
            return true;
        }
        long now = System.nanoTime();
        if (ready == 0) {
            ready = now;
        }
        done = arrived && now - since > REST * 1.0e9f && even >= 10 || now - ready > 1_500_000_000L;
        return done;
    }
}
