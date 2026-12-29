package atlas.mixin;

import atlas.Curtain;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelLoadTracker.class)
public abstract class CurtainMixin {
    @Inject(method = "startClientLoad", at = @At("HEAD"))
    private void atlas$begin(CallbackInfo ci) {
        Curtain.begin();
    }

    @Inject(method = "loadingPacketsReceived", at = @At("HEAD"))
    private void atlas$arrived(CallbackInfo ci) {
        Curtain.arrived();
    }

    @Inject(method = "isLevelReady", at = @At("RETURN"), cancellable = true)
    private void atlas$whenEven(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue() && !Curtain.open()) {
            cir.setReturnValue(false);
        }
    }
}
