package atlas.mixin;

import atlas.Pump;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** JEI's search index, word by word. */
@Pseudo
@Mixin(targets = "mezz.jei.modshade.org.apache.lucene.codecs.lucene103.blocktree.Lucene103BlockTreeTermsWriter$TermsWriter", remap = false)
public abstract class JeiTermsMixin {
    @Inject(method = "write", at = @At("HEAD"), remap = false, require = 0)
    private void atlas$between(CallbackInfo ci) {
        Pump.beat();
    }
}
