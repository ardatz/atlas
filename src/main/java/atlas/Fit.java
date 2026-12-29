package atlas;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Atlas's own screens are drawn for at least 600 by 338 pixels and shrink in smaller windows; nothing falls off. */
public final class Fit {
    private Fit() {
    }

    public static float factor(Screen screen) {
        if (!(screen instanceof Room) || screen instanceof HudEditor) { // that one shows the game screen at its real size
            return 1.0f;
        }
        var window = Minecraft.getInstance().getWindow();
        return Math.min(1.0f, Math.min(window.getGuiScaledWidth() / 600.0f, window.getGuiScaledHeight() / 338.0f));
    }

    public static int canvas(Screen screen, int size) {
        return (int) Math.ceil(size / factor(screen) - 0.001f);
    }
}
