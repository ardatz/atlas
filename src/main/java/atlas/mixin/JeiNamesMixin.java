package atlas.mixin;

import atlas.AtlasNames;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The same for JEI's search, when JEI is installed. */
@Pseudo
@Mixin(targets = "mezz.jei.gui.ingredients.ListElementInfo", remap = false)
public abstract class JeiNamesMixin {
    @Inject(method = "getTooltipStrings", at = @At("HEAD"), remap = false, require = 0)
    private void atlas$between(CallbackInfoReturnable<java.util.Set<String>> cir) {
        atlas.Pump.beat();
    }

    @Inject(method = "createNames", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private void atlas$otherLanguage(CallbackInfoReturnable<List<String>> cir) {
        List<String> names = new ArrayList<>(cir.getReturnValue());
        for (String name : cir.getReturnValue()) {
            for (String extra : AtlasNames.extra(name)) {
                names.add(extra.toLowerCase(Locale.ROOT));
            }
        }
        cir.setReturnValue(names);
    }
}
