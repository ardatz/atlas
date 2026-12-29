package atlas.mixin;

import atlas.Pump;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.resources.model.sprite.AtlasManager$PendingStitch")
public abstract class PumpAtlasMixin {
    @Inject(method = "joinAndUpload", at = @At("HEAD"))
    private void atlas$between(CallbackInfo ci) {
        Pump.beat();
    }
}
