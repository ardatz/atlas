package atlas.mixin;

import atlas.Pump;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** JEI's anvil recipes, item by item. */
@Pseudo
@Mixin(targets = "mezz.jei.library.plugins.vanilla.anvil.AnvilRecipeMaker", remap = false)
public abstract class JeiAnvilMixin {
    @Inject(method = {"getEnchantedIngredients"}, at = @At("HEAD"), remap = false, require = 0)
    private void atlas$between(CallbackInfoReturnable<?> ci) {
        Pump.beat();
    }
}
