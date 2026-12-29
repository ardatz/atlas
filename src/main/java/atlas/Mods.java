package atlas;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.Screen;

/** Other mods this one opens the doors of. */
public final class Mods {
    private static final String VERSION = FabricLoader.getInstance().getModContainer("atlas")
            .map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("");

    private Mods() {
    }

    public static String version() {
        return VERSION;
    }

    /** ModMenu's list, or null without it. */
    public static Screen menu(Screen parent) {
        return open("com.terraformersmc.modmenu.gui.ModsScreen", parent);
    }

    /** Sodium's video settings, or null without it. */
    public static Screen sodium(Screen parent) {
        if (!FabricLoader.getInstance().isModLoaded("sodium")) {
            return null;
        }
        for (String name : new String[]{"net.caffeinemc.mods.sodium.client.gui.VideoSettingsScreen", "net.caffeinemc.mods.sodium.client.gui.SodiumOptionsGUI"}) {
            Screen s = open(name, parent);
            if (s != null) {
                return s;
            }
        }
        return null;
    }

    private static Screen open(String name, Screen parent) {
        try {
            Class<?> c = Class.forName(name);
            for (var m : c.getDeclaredMethods()) {
                if (m.getName().equals("createScreen") && java.lang.reflect.Modifier.isStatic(m.getModifiers()) && m.getParameterCount() == 1) {
                    m.setAccessible(true);
                    return (Screen) m.invoke(null, parent);
                }
            }
            for (var k : c.getDeclaredConstructors()) {
                if (k.getParameterCount() == 1 && k.getParameterTypes()[0].isAssignableFrom(Screen.class)) {
                    k.setAccessible(true);
                    return (Screen) k.newInstance(parent);
                }
            }
        } catch (ReflectiveOperationException | LinkageError e) {
            // not there, or a version that opens differently
        }
        return null;
    }
}
