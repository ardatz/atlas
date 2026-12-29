package atlas.mixin;

import atlas.AtlasSettingsSearch;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.gui.screens.options.controls.ControlsScreen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(OptionsSubScreen.class)
public abstract class SettingsSearchMixin extends Screen {
    @Unique
    private String atlas$query = "";

    private SettingsSearchMixin() {
        super(null);
    }

    @Inject(method = "init", at = @At("RETURN"))
    private void atlas$search(CallbackInfo ci) {
        if (atlas.Atlas.off()) {
            return;
        }
        Object self = this;
        net.minecraft.client.gui.components.AbstractSelectionList<?> list = null;
        if (self instanceof ControlsScreen) {
            list = ((OptionsSubScreenAccessor) self).atlas$list();
        } else if (self instanceof KeyBindsScreen) {
            list = ((KeyBindsScreenAccessor) self).atlas$keys();
        }
        if (list == null) {
            return;
        }
        EditBox box = AtlasSettingsSearch.box(this.font, this.width, list);
        // keep what was typed when the window is resized
        box.setValue(this.atlas$query);
        java.util.function.Consumer<String> remember = q -> this.atlas$query = q;
        ((EditBoxAccessor) box).atlas$setResponder(((EditBoxAccessor) box).atlas$responder().andThen(remember));
        this.addRenderableWidget(box);
    }
}
