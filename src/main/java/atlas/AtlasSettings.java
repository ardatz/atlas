package atlas;

import atlas.stage.Place;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class AtlasSettings extends Room {
    public AtlasSettings(Screen parent) {
        super(Component.literal("Atlas"), parent);
    }

    @Override
    protected Place place() {
        return Place.ANVIL;
    }
}
