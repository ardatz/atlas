package atlas.mixin;

import atlas.Pump;
import net.minecraft.client.renderer.entity.EntityRenderers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderers.class)
public abstract class PumpEntitiesMixin {
    /** Once for every kind of creature. */
    @Inject(method = "lambda$createEntityRenderers$0", at = @At("HEAD"), require = 0)
    private static void atlas$between(CallbackInfo ci) {
        Pump.beat();
    }
}
