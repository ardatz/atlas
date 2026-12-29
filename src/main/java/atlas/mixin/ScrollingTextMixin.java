package atlas.mixin;

import atlas.Atlas;
import atlas.Motion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.TextAlignment;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Words that are a little too long for their button become smaller, instead of sliding to and fro in it for ever. */
@Mixin(targets = "net.minecraft.client.gui.GuiGraphicsExtractor$RenderingTextCollector")
public abstract class ScrollingTextMixin {
    @Inject(method = "acceptScrolling", at = @At("HEAD"), cancellable = true)
    private void atlas$fit(Component message, int centre, int left, int right, int top, int bottom, ActiveTextCollector.Parameters p, CallbackInfo ci) {
        if (Atlas.off()) {
            return;
        }
        int w = Minecraft.getInstance().font.width(message);
        int room = right - left;
        if (w <= room || room <= 0 || room < w * 0.6f && !Motion.reduced()) {
            return;
        }
        float s = (float) room / w;
        Matrix3x2f pose = new Matrix3x2f(p.pose()).translate((left + right) * 0.5f, (top + bottom) * 0.5f + 0.5f).scale(s);
        ((ActiveTextCollector) this).accept(TextAlignment.CENTER, 0, -4, p.withPose(pose), message);
        ci.cancel();
    }
}
