package atlas.mixin;

import atlas.world.Arrival;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(LivingEntityRenderer.class)
public abstract class ArrivalMixin {
    @WrapMethod(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V")
    private void atlas$arrive(LivingEntityRenderState state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera, Operation<Void> original) {
        if (!(state instanceof AvatarRenderState you)) {
            original.call(state, pose, out, camera);
            return;
        }
        pose.pushPose();
        Arrival.body(you, pose, out);
        original.call(state, pose, out, camera);
        pose.popPose();
    }
}
