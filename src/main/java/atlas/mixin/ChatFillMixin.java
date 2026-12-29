package atlas.mixin;

import atlas.Talk;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = {"net.minecraft.client.gui.components.ChatComponent$DrawingBackgroundGraphicsAccess", "net.minecraft.client.gui.components.ChatComponent$DrawingFocusedGraphicsAccess"})
public class ChatFillMixin {
    @Shadow(remap = false)
    @Final
    private GuiGraphicsExtractor graphics;

    @Inject(method = "fill", at = @At("HEAD"), cancellable = true)
    private void atlas$line(int x0, int y0, int x1, int y1, int color, CallbackInfo ci) {
        if (x0 < 0 && x1 > 20 && Talk.on()) {
            Talk.line(this.graphics, x0, y0, x1, y1, color);
            ci.cancel();
        }
    }
}
