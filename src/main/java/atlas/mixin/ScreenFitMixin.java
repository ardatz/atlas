package atlas.mixin;

import atlas.Fit;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenFitMixin {
    @Unique
    private boolean atlas$pushed;

    @ModifyVariable(method = {"init(II)V", "resize(II)V"}, at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int atlas$width(int width) {
        return Fit.canvas((Screen) (Object) this, width);
    }

    @ModifyVariable(method = {"init(II)V", "resize(II)V"}, at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private int atlas$height(int height) {
        return Fit.canvas((Screen) (Object) this, height);
    }

    @Inject(method = "extractRenderStateWithTooltipAndSubtitles(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V", at = @At("HEAD"))
    private void atlas$begin(GuiGraphicsExtractor g, int mouseX, int mouseY, float a, CallbackInfo ci) {
        float f = Fit.factor((Screen) (Object) this);
        this.atlas$pushed = f < 1.0f;
        if (this.atlas$pushed) {
            g.pose().pushMatrix();
            g.pose().scale(f, f);
        }
    }

    @Inject(method = "extractRenderStateWithTooltipAndSubtitles(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V", at = @At("RETURN"))
    private void atlas$end(GuiGraphicsExtractor g, int mouseX, int mouseY, float a, CallbackInfo ci) {
        if (this.atlas$pushed) {
            this.atlas$pushed = false;
            g.pose().popMatrix();
        }
    }
}
