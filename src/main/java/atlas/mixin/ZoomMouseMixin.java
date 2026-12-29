package atlas.mixin;

import atlas.AtlasZoom;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** While zoomed the wheel changes the zoom instead of the hotbar, and the view turns more slowly. */
@Mixin(MouseHandler.class)
public class ZoomMouseMixin {
    @Shadow
    private double accumulatedDX;

    @Shadow
    private double accumulatedDY;

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void atlas$zoomScroll(long window, double x, double y, CallbackInfo ci) {
        if (AtlasZoom.active()) {
            AtlasZoom.scroll(y);
            ci.cancel();
        }
    }

    @Inject(method = "turnPlayer", at = @At("HEAD"))
    private void atlas$zoomSensitivity(double movementTime, CallbackInfo ci) {
        double zoom = AtlasZoom.current();
        if (zoom > 1.0) {
            this.accumulatedDX /= zoom;
            this.accumulatedDY /= zoom;
        }
    }
}
