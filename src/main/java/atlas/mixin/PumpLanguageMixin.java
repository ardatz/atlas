package atlas.mixin;

import atlas.Pump;
import net.minecraft.client.resources.language.ClientLanguage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLanguage.class)
public abstract class PumpLanguageMixin {
    @Inject(method = "appendFrom", at = @At("HEAD"))
    private static void atlas$between(CallbackInfo ci) {
        Pump.beat();
    }
}
