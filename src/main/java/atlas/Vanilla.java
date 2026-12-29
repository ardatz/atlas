package atlas;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/** The way out and back: Atlas steps aside completely, and the game's options get a button to return. */
public final class Vanilla {
    private Vanilla() {
    }

    /** The font belongs to the look, so the resources are loaded once more. */
    public static void changed() {
        Minecraft mc = Minecraft.getInstance();
        Type.forget();
        mc.reloadResourcePacks().thenRunAsync(() -> mc.gui.setScreen(null), mc);
    }

    public static Button back(int x, int y) {
        return Button.builder(Component.literal(AtlasLang.t("Atlas'a dön")), b -> {
            Atlas.Set.VANILLA.set(0);
            changed();
        }).bounds(x, y, 98, 20).build();
    }
}
