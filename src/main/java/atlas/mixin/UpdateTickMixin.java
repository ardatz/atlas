package atlas.mixin;

import atlas.AtlasUpdatePrompt;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class UpdateTickMixin {
    @Inject(method = "tick()V", at = @At("TAIL"))
    private void atlas$updateTick(CallbackInfo ci) {
        AtlasUpdatePrompt.tick();
    }
}
