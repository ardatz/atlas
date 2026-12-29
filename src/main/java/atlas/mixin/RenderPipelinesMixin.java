package atlas.mixin;

import atlas.stage.Pipes;
import net.minecraft.client.renderer.RenderPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderPipelines.class)
public class RenderPipelinesMixin {
    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void atlas$pipelines(CallbackInfo ci) {
        Pipes.touch();
    }
}
