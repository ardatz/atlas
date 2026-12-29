package atlas.mixin;

import atlas.Atlas;
import atlas.Motion;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The recipe book folds out from the side of the block it belongs to. */
@Mixin(RecipeBookComponent.class)
public abstract class RecipeBookMixin {
    @Unique
    private float atlas$out;

    @Shadow
    public abstract boolean isVisible();

    @Shadow
    private int getXOrigin() {
        throw new AssertionError();
    }

    @Shadow
    private int getYOrigin() {
        throw new AssertionError();
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void atlas$unfold(GuiGraphicsExtractor g, int mouseX, int mouseY, float a, CallbackInfo ci) {
        this.atlas$out = !this.isVisible() ? 0 : Atlas.off() || Motion.reduced() ? 1 : Math.min(1, this.atlas$out + Motion.dt() / 0.32f);
        g.pose().pushMatrix();
        if (this.atlas$out > 0 && this.atlas$out < 1) {
            float k = Math.max(0.02f, Motion.outBack(this.atlas$out));
            float x = getXOrigin() + 147;
            float y = getYOrigin() + 83;
            g.pose().translate(x, y);
            g.pose().scale(k, 0.9f + 0.1f * k);
            g.pose().translate(-x, -y);
        }
    }

    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void atlas$unfolded(GuiGraphicsExtractor g, int mouseX, int mouseY, float a, CallbackInfo ci) {
        g.pose().popMatrix();
    }
}
