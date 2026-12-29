package atlas.mixin;

import atlas.Atlas;
import atlas.Feel;
import atlas.Paints;
import atlas.Slab;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractButton.class)
public abstract class AbstractButtonMixin extends AbstractWidget.WithInactiveMessage {
    @Unique
    private boolean atlas$moved;

    private AbstractButtonMixin(int x, int y, int w, int h, Component message) {
        super(x, y, w, h, message);
    }

    @Inject(method = "extractWidgetRenderState", at = @At("HEAD"))
    private void atlas$begin(GuiGraphicsExtractor g, int mouseX, int mouseY, float a, CallbackInfo ci) {
        this.atlas$moved = !Atlas.off();
        if (this.atlas$moved) {
            Paints.begin(g, this);
        }
    }

    @Inject(method = "extractWidgetRenderState", at = @At("RETURN"))
    private void atlas$end(GuiGraphicsExtractor g, int mouseX, int mouseY, float a, CallbackInfo ci) {
        if (this.atlas$moved) {
            Paints.end(g);
        }
    }

    @Inject(method = "extractDefaultSprite", at = @At("HEAD"), cancellable = true)
    private void atlas$stone(GuiGraphicsExtractor g, CallbackInfo ci) {
        if (Atlas.off()) {
            return;
        }
        Feel f = Paints.feel(this);
        Paints.button(g, f, this.getX(), this.getY(), this.getWidth(), this.getHeight(), this.active, this.alpha);
        if ((Object) this instanceof CycleButton<?> c && c.getValue() instanceof Boolean on) {
            Paints.lamp(g, f, this.getX() + this.getWidth() - 11, this.getY() + this.getHeight() * 0.5f, 8.5f, on, this.alpha * f.content());
        }
        ci.cancel();
    }

    @Inject(method = "extractDefaultLabel", at = @At("HEAD"), cancellable = true)
    private void atlas$label(ActiveTextCollector output, CallbackInfo ci) {
        if (Atlas.off()) {
            return;
        }
        if (Paints.feel(this).content() < 0.35f) {
            ci.cancel();
        } else if ((Object) this instanceof CycleButton<?> c && c.getValue() instanceof Boolean) {
            // the lamp keeps its end of the button to itself
            int right = this.getX() + this.getWidth() - 21;
            output.acceptScrolling(this.getMessage(), this.getX() + this.getWidth() / 2, this.getX() + 3, right, this.getY(), this.getY() + this.getHeight());
            ci.cancel();
        }
    }

    @Inject(method = "onClick", at = @At("HEAD"))
    private void atlas$press(CallbackInfo ci) {
        Paints.feel(this).pressed();
    }
}
