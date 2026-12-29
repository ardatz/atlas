package atlas.mixin;

import atlas.Pump;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** JEI's search index, while it is written. */
@Pseudo
@Mixin(targets = "mezz.jei.modshade.org.apache.lucene.index.IndexWriter", remap = false)
public abstract class JeiWriterMixin {
    @Inject(method = {"addDocument"}, at = @At("HEAD"), remap = false, require = 0)
    private void atlas$between(CallbackInfoReturnable<?> ci) {
        Pump.beat();
    }
}
