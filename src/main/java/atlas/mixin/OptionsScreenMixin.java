package atlas.mixin;

import atlas.Atlas;
import atlas.Vanilla;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The way back from the original look. */
@Mixin(OptionsScreen.class)
public abstract class OptionsScreenMixin extends Screen {
    private OptionsScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("RETURN"))
    private void atlas$back(CallbackInfo ci) {
        if (Atlas.off()) {
            this.addRenderableWidget(Vanilla.back(this.width - 102, 4));
        }
    }
}
