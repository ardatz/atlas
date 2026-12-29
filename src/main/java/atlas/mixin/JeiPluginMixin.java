package atlas.mixin;

import atlas.Pump;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** JEI goes from plugin to plugin. */
@Pseudo
@Mixin(targets = "mezz.jei.library.load.PluginCallerTimer", remap = false)
public abstract class JeiPluginMixin {
    @Inject(method = {"begin", "end"}, at = @At("HEAD"), remap = false, require = 0)
    private void atlas$between(CallbackInfo ci) {
        Pump.beat();
    }
}
