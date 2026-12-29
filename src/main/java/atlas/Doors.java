package atlas;

import atlas.mixin.JoinMultiplayerScreenAccessor;
import atlas.mixin.SelectWorldScreenAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;

/** Which screen really opens when the game asks for one of its own. */
public final class Doors {
    private Doors() {
    }

    public static Screen open(Screen next, Screen now, boolean outside) {
        try {
            if (next == null) {
                return outside ? new Title() : null;
            }
            Class<?> c = next.getClass();
            if (c == TitleScreen.class) {
                return new Title();
            }
            if (c == VideoSettingsScreen.class) {
                Screen s = Mods.sodium(now);
                return s != null ? s : next;
            }
        } catch (RuntimeException e) {
            // whatever goes wrong here, the game's own screen still works
            System.err.println("[atlas] kept the game's own screen: " + e);
        }
        return next;
    }
}
