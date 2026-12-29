package atlas;

import atlas.stage.Place;
import atlas.stage.Stage;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** A screen of Atlas itself: a place in the menu world, or the game around the player. */
public abstract class Room extends Screen {
    protected final Screen parent;
    private float opened = -1;

    protected Room(Component title, Screen parent) {
        super(title);
        this.parent = parent;
    }

    /** Where the camera stands, when no world is loaded. */
    protected abstract Place place();

    /** Seconds since this screen appeared. */
    protected float age() {
        return opened < 0 ? 0 : Motion.time() - opened;
    }

    /** 0 to 1 for a piece that comes {@code delay} seconds after the screen. */
    protected float in(float delay, float length) {
        return Motion.reduced() ? 1.0f : Motion.clamp01((age() - delay) / length);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        if (opened < 0) {
            opened = Motion.time();
        }
        if (minecraft.level == null) {
            Stage.go(place());
            Stage.veil(0, 0);
            world(g, mouseX, mouseY);
            Stage.show(g, width, height, mouseX, mouseY);
        } else {
            Backdrop.game(g, width, height, 1.0f);
        }
    }

    /** Things of this screen that stand in the menu world. */
    protected void world(GuiGraphicsExtractor g, int mouseX, int mouseY) {
    }

    @Override
    public void onClose() {
        Sfx.close();
        minecraft.gui.setScreen(parent);
    }
}
