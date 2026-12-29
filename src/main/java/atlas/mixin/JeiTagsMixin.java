package atlas.mixin;

import atlas.Pump;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** JEI's tag pages, tag by tag. */
@Pseudo
@Mixin(targets = "mezz.jei.library.plugins.jei.tags.TagInfoRecipeMaker", remap = false)
public abstract class JeiTagsMixin {
    @Inject(method = {"getIngredients"}, at = @At("HEAD"), remap = false, require = 0)
    private static void atlas$between(CallbackInfoReturnable<?> ci) {
        Pump.beat();
    }
}
