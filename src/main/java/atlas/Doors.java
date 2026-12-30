package atlas;

import atlas.mixin.JoinMultiplayerScreenAccessor;
import atlas.mixin.SelectWorldScreenAccessor;
import atlas.stage.Place;
import atlas.stage.Stage;
import atlas.world.Arrival;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;

/** Which screen really opens when the game asks for one of its own. */
public final class Doors {
    private static boolean open;

    private Doors() {
    }

    /** Opens one of the game's own screens as it is. */
    public static void original(Screen s) {
        open = true;
        try {
            Minecraft.getInstance().gui.setScreen(s);
        } finally {
            open = false;
        }
    }

    public static Screen open(Screen next, Screen now, boolean outside) {
        if (open) {
            return next;
        }
        try {
            if (next == null) {
                if (outside) {
                    Voyage.forget();
                    return new Title();
                }
                if (now instanceof LevelLoadingScreen) {
                    boolean portal = Voyage.portal();
                    Shards.go(portal || Stage.place() == Place.HOLE);
                    if (portal) {
                        Arrival.go();
                    }
                    Voyage.forget();
                }
                return null;
            }
            Class<?> c = next.getClass();
            if (next instanceof DisconnectedScreen || next instanceof JoinMultiplayerScreen || next instanceof Servers) {
                Voyage.forget(); // it did not work out
            }
            if (c == TitleScreen.class) {
                Voyage.forget();
                return new Title();
            }
            if (c == PauseScreen.class && ((PauseScreen) next).showsPauseMenu() && Minecraft.getInstance().level != null) {
                return new Pause();
            }
            if (c == SelectWorldScreen.class) {
                return new Worlds(((SelectWorldScreenAccessor) next).atlas$getLastScreen());
            }
            if (c == JoinMultiplayerScreen.class) {
                return new Servers(((JoinMultiplayerScreenAccessor) next).atlas$getLastScreen());
            }
            if (c == OptionsScreen.class) {
                return new Forge(((OptionsScreen) next).getLastScreen());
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
