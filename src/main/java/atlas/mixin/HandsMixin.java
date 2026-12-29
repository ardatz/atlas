package atlas.mixin;

import atlas.AtlasZoom;
import atlas.Motion;
import atlas.world.Flight;
import atlas.world.Hands;
import atlas.world.Lantern;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class HandsMixin {
    @Shadow
    private void renderPlayerArm(PoseStack pose, SubmitNodeCollector out, int light, float equip, float attack, HumanoidArm arm, PlayerRenderState player) {
    }

    /** Hands are left behind as the view backs out of the head. */
    @Inject(method = "submitHandsWithItems", at = @At("HEAD"))
    private void atlas$carry(float partial, PoseStack pose, SubmitNodeCollector out, PlayerRenderState player, FirstPersonHandsAndItemsRenderState state,
                             CallbackInfo ci) {
        float away = Flight.away();
        if (away > 0) {
            pose.translate(0, -away * 0.9f, -away * 0.25f);
        }
    }

    /** Zooming, each hand leaves to its own side with what it holds. */
    @WrapMethod(method = "submitArmWithItem")
    private void atlas$aside(PlayerRenderState player, FirstPersonHandsAndItemsRenderState state, float partial, float xRot, InteractionHand hand, float attack,
                             ItemStack stack, float equip, PoseStack pose, SubmitNodeCollector out, int light, Operation<Void> original) {
        float aside = AtlasZoom.aside();
        if (aside >= 1) {
            return;
        }
        pose.pushPose();
        if (aside > 0) {
            boolean right = player.avatarRenderState == null || (player.avatarRenderState.mainArm == HumanoidArm.RIGHT) == (hand == InteractionHand.MAIN_HAND);
            float way = Motion.smooth(aside) * 1.7f;
            pose.translate(right ? way : -way, 0, 0);
        }
        original.call(player, state, partial, xRot, hand, attack, stack, equip, pose, out, light);
        pose.popPose();
    }

    @Inject(method = "submitArmWithItem", at = @At("HEAD"))
    private void atlas$base(PlayerRenderState player, FirstPersonHandsAndItemsRenderState state, float partial, float xRot, InteractionHand hand, float attack,
                            ItemStack stack, float equip, PoseStack pose, SubmitNodeCollector out, int light, CallbackInfo ci) {
        Hands.base(pose);
    }

    @Inject(method = "submitArmWithItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"))
    private void atlas$hold(PlayerRenderState player, FirstPersonHandsAndItemsRenderState state, float partial, float xRot, InteractionHand hand, float attack,
                            ItemStack stack, float equip, PoseStack pose, SubmitNodeCollector out, int light, CallbackInfo ci) {
        AvatarRenderState who = player.avatarRenderState;
        if (who != null && Lantern.is(stack)) {
            boolean right = (who.mainArm == HumanoidArm.RIGHT) == (hand == InteractionHand.MAIN_HAND);
            pose.pushPose();
            org.joml.Vector3f fist = Hands.fist(pose, right);
            Hands.back(pose);
            Lantern.hang(pose, out, stack, right, fist, attack, light);
            if (!who.isInvisible) {
                Hands.arm(pose, right, attack, equip);
                this.renderPlayerArm(pose, out, light, equip, attack, right ? HumanoidArm.RIGHT : HumanoidArm.LEFT, player);
            }
            pose.popPose();
            return;
        }
        if (!Hands.on() || who == null || who.isInvisible) {
            return;
        }
        boolean main = hand == InteractionHand.MAIN_HAND;
        ItemStackRenderState item = main ? state.mainHandRenderState : state.offHandRenderState;
        boolean right = (who.mainArm == HumanoidArm.RIGHT) == main;
        boolean using = who.isUsingItem && state.useItemRemainingTicks > 0 && who.useItemHand == hand;
        if (item.isEmpty()) {
            return;
        }
        if (stack.getItem() instanceof ShieldItem) {
            Hands.shield(pose, item, right, using);
        } else if (main) {
            Hands.take(pose, item, stack, right, using);
        } else {
            net.minecraft.world.item.ItemUseAnimation use = stack.getUseAnimation();
            if (using && (use == net.minecraft.world.item.ItemUseAnimation.EAT || use == net.minecraft.world.item.ItemUseAnimation.DRINK)) {
                Hands.mouth(pose, 1);
            }
            return;
        }
        pose.pushPose();
        Hands.arm(pose, right, attack, equip);
        this.renderPlayerArm(pose, out, light, equip, attack, right ? HumanoidArm.RIGHT : HumanoidArm.LEFT, player);
        pose.popPose();
    }

    /** A lantern hangs from its chain already. */
    @WrapWithCondition(method = "submitArmWithItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"))
    private boolean atlas$hung(ItemStackRenderState item, PoseStack pose, SubmitNodeCollector out, int light, int overlay, int outline, @Local(argsOnly = true) ItemStack stack) {
        return !Lantern.is(stack);
    }

    @Inject(method = "submitArmWithItem", at = @At("RETURN"))
    private void atlas$done(CallbackInfo ci) {
        Hands.slim = false;
    }
}
