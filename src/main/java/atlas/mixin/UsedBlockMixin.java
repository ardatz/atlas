package atlas.mixin;

import atlas.Packs;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The game only says "a chest was opened"; which one it was is known here. */
@Mixin(MultiPlayerGameMode.class)
public abstract class UsedBlockMixin {
    @Inject(method = "useItemOn", at = @At("HEAD"))
    private void atlas$used(LocalPlayer player, InteractionHand hand, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
        Packs.used(player.level().getBlockState(hit.getBlockPos()).getBlock());
    }
}
