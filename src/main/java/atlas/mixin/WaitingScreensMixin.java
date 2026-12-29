package atlas.mixin;

import atlas.Atlas;
import atlas.Voyage;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** "Saving world", "Reading world data": moments without a number. */
@Mixin(GenericMessageScreen.class)
public abstract class WaitingScreensMixin extends Screen {
    private WaitingScreensMixin(Component title) {
        super(title);
    }

    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void atlas$voyage(GuiGraphicsExtractor g, int mouseX, int mouseY, float a, CallbackInfo ci) {
        if (!Atlas.off()) {
            Voyage.draw(g, this.width, this.height, -1, this.title.getString(), false);
            ci.cancel();
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        if (Atlas.off()) {
            super.extractRenderState(g, mouseX, mouseY, a);
        }
    }
}
