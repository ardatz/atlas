package atlas;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.Overlay;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.Screen;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;

/**
 * Keeps loading screens moving while the game is busy.
 * <p>
 * Loading does a lot of its work, and all of its waiting, on the thread that also draws. Between two pieces of that
 * work, and while it waits, this draws the loading screen once more: always on the game's own thread, never from within
 * a frame, and with the same call the game itself uses for it ({@code renderFrame(false)}, which leaves the world out).
 * Nothing is moved to another thread except waiting for the network.
 */
public final class Pump {
    private static final long STEP = 14_000_000L;
    private static long last;
    private static boolean drawing;
    private static boolean inside;
    /** The loading overlay, once it hides everything behind it. */
    private static Overlay cover;
    /** The loading overlay, once everything is loaded and it only fades away. */
    private static Overlay past;

    private Pump() {
    }

    public static void begin() {
        drawing = true;
    }

    public static void end() {
        drawing = false;
        last = System.nanoTime();
    }

    public static void cover(Overlay overlay) {
        cover = overlay;
    }

    public static void past(Overlay overlay) {
        past = overlay;
    }

    /** True while an extra frame is drawn in the middle of a reload: fonts and block textures may be half replaced. */
    public static boolean bare() {
        return inside && cover != null && Minecraft.getInstance().gui.overlay() == cover;
    }

    private static boolean waiting(Minecraft mc) {
        if (mc.gui == null) {
            return false;
        }
        Overlay overlay = mc.gui.overlay();
        if (overlay != null && overlay != past) {
            return overlay == cover;
        }
        Screen s = mc.gui.screen();
        return s instanceof LevelLoadingScreen || s instanceof GenericMessageScreen || s instanceof ProgressScreen || s instanceof ConnectScreen;
    }

    /** Called between pieces of work. Costs a look at the clock unless a frame is due. */
    public static void beat() {
        if (last == 0L || drawing || inside) { // 0: the game has not drawn a frame of its own yet
            return;
        }
        long now = System.nanoTime();
        if (now - last < STEP) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || !mc.isSameThread() || Atlas.off() || !waiting(mc)) {
            return;
        }
        // a frame limit is kept by sleeping inside the frame: not coming early means not losing time to it
        int limit = mc.gameRenderer.gameRenderState().framerateLimit;
        if (limit > 0 && limit < 60 && now - last < 1_000_000_000L / limit) {
            return;
        }
        inside = true;
        try {
            RenderSystem.pumpEvents(((atlas.mixin.EventsAccessor) mc).atlas$events());
            mc.renderFrame(false);
        } finally {
            inside = false;
            last = System.nanoTime();
        }
    }

    /** Runs something that only waits for the network on another thread, and draws until its answer is there. */
    public static <T> T away(Callable<T> work) throws Exception {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || !mc.isSameThread() || Atlas.off() || !waiting(mc)) {
            return work.call();
        }
        FutureTask<T> task = new FutureTask<>(work);
        Thread t = new Thread(task, "Atlas-wait");
        t.setDaemon(true);
        t.start();
        while (!task.isDone()) {
            beat();
            Thread.sleep(1);
        }
        try {
            return task.get();
        } catch (ExecutionException e) {
            if (e.getCause() instanceof Exception x) {
                throw x;
            }
            throw e;
        }
    }
}
