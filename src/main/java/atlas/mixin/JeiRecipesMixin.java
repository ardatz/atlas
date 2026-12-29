package atlas.mixin;

import atlas.Pump;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** JEI prepares itself while a world opens; between two recipes the loading screen may move. */
@Pseudo
@Mixin(targets = "mezz.jei.library.recipes.RecipeManagerInternal", remap = false)
public abstract class JeiRecipesMixin {
    @Inject(method = {"addRecipe"}, at = @At("HEAD"), remap = false, require = 0)
    private void atlas$between(CallbackInfoReturnable<?> ci) {
        Pump.beat();
    }
}
