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
    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void atlas$on(GuiGraphicsExtractor g, CallbackInfo ci) {
        Sprites.toast = true;
        atlas.Play.toasts(g);
    }

    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void atlas$off(GuiGraphicsExtractor g, CallbackInfo ci) {
        Sprites.toast = false;
        g.pose().popMatrix();
    }
}
