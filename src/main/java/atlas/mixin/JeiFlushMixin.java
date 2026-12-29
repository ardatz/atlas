package atlas.mixin;

import atlas.Pump;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** JEI's search index, when a piece of it is finished. */
@Pseudo
@Mixin(targets = "mezz.jei.modshade.org.apache.lucene.index.IndexingChain", remap = false)
public abstract class JeiFlushMixin {
    @Inject(method = {"flush"}, at = @At("HEAD"), remap = false, require = 0)
    private void atlas$between(CallbackInfoReturnable<?> ci) {
        Pump.beat();
    }
}
