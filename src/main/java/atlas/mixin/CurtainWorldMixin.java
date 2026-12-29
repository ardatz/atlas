package atlas.mixin;

import atlas.Curtain;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(GameRenderer.class)
public abstract class CurtainWorldMixin {
    /** The same switch with which the game itself leaves the world out of a frame. */
    @ModifyVariable(method = "extract", at = @At("HEAD"), argsOnly = true)
    private boolean atlas$behindTheCurtain(boolean world) {
        return Curtain.world(world);
    }
}
