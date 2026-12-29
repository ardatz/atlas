package atlas.mixin;

import atlas.Sprites;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.ToastManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ToastManager.class)
public class ToastMixin {
    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void atlas$on(GuiGraphicsExtractor g, CallbackInfo ci) {
        if (atlas.Pump.bare()) { // its letters and pictures may just be in the middle of being replaced
            ci.cancel();
            return;
        }
        Sprites.toast = true;
        atlas.Play.toasts(g);
    }

    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void atlas$off(GuiGraphicsExtractor g, CallbackInfo ci) {
        Sprites.toast = false;
        g.pose().popMatrix();
    }
}
