package atlas.mixin;

import atlas.Talk;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ChatScreen.class)
public class ChatScreenMixin {
    /** A click lands on the words where they are drawn. */
    @com.llamalad7.mixinextras.injector.ModifyExpressionValue(method = "mouseClicked", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/input/MouseButtonEvent;x()D"))
    private double atlas$x(double x) {
        return x - Talk.shiftX();
    }

    @com.llamalad7.mixinextras.injector.ModifyExpressionValue(method = "mouseClicked", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/input/MouseButtonEvent;y()D"))
    private double atlas$y(double y) {
        return y - Talk.shiftY();
    }

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"))
    private void atlas$input(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int color, Operation<Void> original) {
        if (Talk.on()) {
            Talk.input(g, x0, y0, x1, y1);
        } else {
            original.call(g, x0, y0, x1, y1, color);
        }
    }
}
