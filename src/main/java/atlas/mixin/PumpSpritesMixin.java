package atlas.mixin;

import atlas.Pump;
import net.minecraft.client.renderer.texture.TextureAtlas;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TextureAtlas.class)
public abstract class PumpSpritesMixin {
    /** Moving textures prepare themselves one by one; there are many of them. */
    @Inject(method = "uploadInitialContents", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;uploadFirstFrame(Lcom/mojang/renderpearl/api/textures/GpuTexture;I)V"), require = 0)
    private void atlas$between(CallbackInfo ci) {
        Pump.beat();
    }
}
