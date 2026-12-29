package atlas.mixin;

import atlas.Pump;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** JEI times its own steps; that is where the loading screen may move. */
@Pseudo
@Mixin(targets = "mezz.jei.common.util.LoggedTimer", remap = false)
public abstract class JeiTimerMixin {
    @Inject(method = {"start", "stop"}, at = @At("HEAD"), remap = false, require = 0)
    private void atlas$between(CallbackInfo ci) {
        Pump.beat();
    }
}
