package atlas.mixin;

import atlas.Pump;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** JEI's search index, entry by entry. */
@Pseudo
@Mixin(targets = "mezz.jei.common.search.LuceneSearchStorage", remap = false)
public abstract class JeiIndexMixin {
    @Inject(method = {"put", "writeToIndex"}, at = @At("HEAD"), remap = false, require = 0)
    private void atlas$between(CallbackInfo ci) {
        Pump.beat();
    }
}
