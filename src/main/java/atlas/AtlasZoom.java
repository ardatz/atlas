package atlas;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Hold the key to zoom, scroll to change how far; eased both ways. */
public final class AtlasZoom {
    public static final KeyMapping KEY = new KeyMapping("key.atlas.zoom", InputConstants.Type.KEYBOARD,
            InputConstants.KEY_C, KeyMapping.Category.MISC);

    private static final double DEFAULT = 4.0;
    private static double chosen = DEFAULT;
    private static double current = 1.0;
    private static long lastNanos;
    /** 0: the hands are where they belong, 1: both are out of the picture. */
    private static float aside;

    private AtlasZoom() {
    }

    public static boolean active() {
        return KEY.isDown() && Minecraft.getInstance().gui.screen() == null;
    }

    /** The magnification for this frame. */
    public static float update() {
        long now = System.nanoTime();
        double dt = lastNanos == 0L ? 0.016 : Math.min(0.1, (now - lastNanos) / 1.0e9);
        lastNanos = now;
        boolean on = active();
        aside = Motion.reduced() ? (on ? 1 : 0) : Motion.clamp01(aside + (float) dt / (on ? 0.20f : -0.26f));
        double target = on ? chosen : 1.0;
        // eased on a log scale, so zooming in and out feels equally quick at any strength
        current = Math.exp(Math.log(current) + (Math.log(target) - Math.log(current)) * (Motion.none() ? 1.0 : 1.0 - Math.exp(-dt * 14.0)));
        if (!on && current < 1.005) {
            current = 1.0;
            chosen = DEFAULT;
        }
        return (float) current;
    }

    /** How far the hands have moved out to their sides to leave the view free. */
    public static float aside() {
        return aside;
    }

    public static double current() {
        return current;
    }

    public static void scroll(double amount) {
        chosen = Math.clamp(chosen * Math.pow(1.25, amount), 1.5, 30.0);
    }

    public static double factor() {
        return current;
    }
}
