package atlas.mixin;

import atlas.Pump;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** JEI's list of items, item by item. */
@Pseudo
@Mixin(targets = "mezz.jei.library.plugins.vanilla.ingredients.ItemStackListFactory", remap = false)
public abstract class JeiItemsMixin {
    @Inject(method = {"safeGetUid"}, at = @At("HEAD"), remap = false, require = 0)
    private static void atlas$between(CallbackInfoReturnable<?> ci) {
        Pump.beat();
    }
}
