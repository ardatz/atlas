package atlas.mixin;

import atlas.Atlas;
import atlas.Feel;
import atlas.Paints;
import atlas.Sfx;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSliderButton.class)
public abstract class AbstractSliderButtonMixin extends AbstractWidget.WithInactiveMessage {
    @Shadow
    protected double value;
    @Unique
    private int atlas$notch = -1;

    private AbstractSliderButtonMixin(int x, int y, int w, int h, Component message) {
        super(x, y, w, h, message);
    }

    @Inject(method = "extractWidgetRenderState", at = @At("HEAD"), cancellable = true)
    private void atlas$groove(GuiGraphicsExtractor g, int mouseX, int mouseY, float a, CallbackInfo ci) {
        if (Atlas.off()) {
            return;
        }
        Feel f = Paints.begin(g, this);
        Paints.slider(g, f, this.getX(), this.getY(), this.getWidth(), this.getHeight(), (float) this.value, this.active, this.alpha);
        int notch = (int) (this.value * 24);
        if (notch != this.atlas$notch) {
            if (this.atlas$notch >= 0) {
                Sfx.notch((float) this.value);
            }
            this.atlas$notch = notch;
        }
        if (f.content() > 0.35f) {
            g.pose().pushMatrix();
            g.pose().translate(0, -3.0f);
            this.extractScrollingStringOverContents(g.textRendererForWidget(this, GuiGraphicsExtractor.HoveredTextEffects.NONE), this.getMessage(), 2);
            g.pose().popMatrix();
        }
        this.handleCursor(g);
        Paints.end(g);
        ci.cancel();
    }
}
