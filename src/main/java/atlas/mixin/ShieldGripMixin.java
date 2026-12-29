package atlas.mixin;

import atlas.world.Hands;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.object.equipment.ShieldModel;
import net.minecraft.client.renderer.special.ShieldSpecialRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;
import java.util.Map;

/**
 * In the player's own hands a shield has a slim bar across it on two mounts, which a fist fits round, in place of the thick block.
 * Its plate, and the picture on both, stay those of the game or of the resource pack.
 */
@Mixin(ShieldSpecialRenderer.class)
public class ShieldGripMixin {
    @Unique
    private ShieldModel atlas$slim;

    @ModifyExpressionValue(method = "submit(Lnet/minecraft/core/component/DataComponentMap;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;IIZI)V", at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/renderer/special/ShieldSpecialRenderer;model:Lnet/minecraft/client/model/object/equipment/ShieldModel;"))
    private ShieldModel atlas$grip(ShieldModel model) {
        if (!Hands.slim) {
            return model;
        }
        if (this.atlas$slim == null) {
            MeshDefinition mesh = new MeshDefinition();
            mesh.getRoot().addOrReplaceChild("handle", CubeListBuilder.create()
                    .texOffs(31, 5).addBox(-0.5F, -3.0F, 2.0F, 1.0F, 6.0F, 1.0F)
                    .texOffs(29, 3).addBox(-0.5F, -3.0F, -1.0F, 1.0F, 1.0F, 3.0F)
                    .texOffs(29, 3).addBox(-0.5F, 2.0F, -1.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(0, -Hands.BAR, 0, 0, 0, (float) Math.PI / 2)); // across the forearm
            ModelPart handle = LayerDefinition.create(mesh, 64, 64).bakeRoot().getChild("handle");
            this.atlas$slim = new ShieldModel(new ModelPart(List.of(), Map.of("plate", model.plate(), "handle", handle)));
        }
        return this.atlas$slim;
    }
}
