package atlas.mixin;

import atlas.Pump;
import net.minecraft.client.gui.font.FontSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FontSet.class)
public abstract class PumpFontMixin {
    /** Once for every character that a font has. */
    @Inject(method = "lambda$selectProviders$0", at = @At("HEAD"), require = 0)
    private void atlas$between(CallbackInfo ci) {
        Pump.beat();
    }
}
