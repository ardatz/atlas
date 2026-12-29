package atlas.mixin;

import atlas.world.Hands;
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
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public class HandsMixin {
    @Unique
    private boolean atlas$pair;

    @Inject(method = "submitHandsWithItems", at = @At("HEAD"))
    private void atlas$carry(float partial, PoseStack pose, SubmitNodeCollector out, PlayerRenderState player, FirstPersonHandsAndItemsRenderState state,
                             CallbackInfo ci) {
        if (Hands.on() && player.avatarRenderState != null) {
            Hands.carry(pose, player.avatarRenderState);
        }
    }

    @Inject(method = "submitArmWithItem", at = @At("HEAD"))
    private void atlas$base(PlayerRenderState player, FirstPersonHandsAndItemsRenderState state, float partial, float xRot, InteractionHand hand, float attack,
                            ItemStack stack, float equip, PoseStack pose, SubmitNodeCollector out, int light, CallbackInfo ci) {
        Hands.base(pose, equip);
        this.atlas$pair = false;
    }

    @Inject(method = "submitArmWithItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"))
    private void atlas$hold(PlayerRenderState player, FirstPersonHandsAndItemsRenderState state, float partial, float xRot, InteractionHand hand, float attack,
                            ItemStack stack, float equip, PoseStack pose, SubmitNodeCollector out, int light, CallbackInfo ci) {
        AvatarRenderState who = player.avatarRenderState;
        if (!Hands.on() || who == null) {
            return;
        }
        boolean main = hand == InteractionHand.MAIN_HAND;
        ItemStackRenderState item = main ? state.mainHandRenderState : state.offHandRenderState;
        boolean using = who.isUsingItem && state.useItemRemainingTicks > 0 && who.useItemHand == hand;
        float held = (main ? state.mainHandUseDuration : state.offHandUseDuration) - (state.useItemRemainingTicks - partial + 1);
        float full = Math.max(1, stack.is(net.minecraft.world.item.Items.CROSSBOW) ? (main ? state.mainHandChargeDuration : state.offHandChargeDuration) : 20);
        Hands.hold(pose, out, light, main ? who.mainArm : who.mainArm.getOpposite(), item, stack, who, using, held / full);
    }

    @Inject(method = "applyItemArmTransform", at = @At("TAIL"))
    private void atlas$raise(PoseStack pose, HumanoidArm arm, float equip, CallbackInfo ci) {
        if (Hands.on()) {
            Hands.raise(pose, arm);
        }
    }

    @Inject(method = "renderPlayerArm", at = @At("HEAD"), cancellable = true)
    private void atlas$empty(PoseStack pose, SubmitNodeCollector out, int light, float equip, float attack, HumanoidArm arm, PlayerRenderState player,
                             CallbackInfo ci) {
        if (Hands.on() && player.avatarRenderState != null) {
            if (!player.avatarRenderState.isInvisible && !this.atlas$map()) {
                Hands.empty(pose, out, light, arm, player.avatarRenderState, attack, equip);
            }
            ci.cancel();
        }
    }

    @Unique
    private boolean atlas$map;

    @Unique
    private boolean atlas$map() {
        return this.atlas$map;
    }

    @Inject(method = "renderOneHandedMap", at = @At("HEAD"))
    private void atlas$oneOn(CallbackInfo ci) {
        this.atlas$map = true;
    }

    @Inject(method = "renderOneHandedMap", at = @At("RETURN"))
    private void atlas$oneOff(CallbackInfo ci) {
        this.atlas$map = false;
    }

    @Inject(method = "renderMapHand", at = @At("HEAD"), cancellable = true)
    private void atlas$mapHand(CallbackInfo ci) {
        if (Hands.on()) {
            this.atlas$pair = true;
            ci.cancel();
        }
    }

    @Unique
    private static HumanoidArm atlas$side = HumanoidArm.RIGHT;
    @Unique
    private AvatarRenderState atlas$who;

    @Inject(method = "submitArmWithItem", at = @At("HEAD"))
    private void atlas$who(PlayerRenderState player, FirstPersonHandsAndItemsRenderState state, float partial, float xRot, InteractionHand hand, float attack,
                           ItemStack stack, float equip, PoseStack pose, SubmitNodeCollector out, int light, CallbackInfo ci) {
        this.atlas$who = player.avatarRenderState;
        if (this.atlas$who != null) {
            atlas$side = hand == InteractionHand.MAIN_HAND ? this.atlas$who.mainArm : this.atlas$who.mainArm.getOpposite();
        }
    }

    @Inject(method = "renderMap", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitCustomGeometry(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;Lnet/minecraft/client/renderer/SubmitNodeCollector$CustomGeometryRenderer;)V"))
    private void atlas$mapGrip(PoseStack pose, SubmitNodeCollector out, int light, ItemStack stack, boolean main, FirstPersonHandsAndItemsRenderState state,
                               CallbackInfo ci) {
        if (!Hands.on() || this.atlas$who == null) {
            return;
        }
        boolean right = atlas$side == HumanoidArm.RIGHT;
        if (this.atlas$pair) {
            Hands.map(pose, out, light, true, this.atlas$who);
            Hands.map(pose, out, light, false, this.atlas$who);
        } else {
            Hands.map(pose, out, light, right, this.atlas$who);
        }
    }
}
