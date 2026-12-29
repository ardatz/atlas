package atlas.mixin;

import atlas.AtlasCompass;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class CompassTickMixin {
    @Inject(method = "tick()V", at = @At("TAIL"))
    private void atlas$compassTick(CallbackInfo ci) {
        if (atlas.Atlas.off()) {
            return;
        }
        AtlasCompass.tick();
    }
}
