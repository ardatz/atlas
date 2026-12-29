package atlas.mixin;

import atlas.Pump;
import net.minecraft.network.PacketProcessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PacketProcessor.class)
public abstract class PumpPacketsMixin {
    @Inject(method = "processQueuedPackets", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/network/PacketProcessor$ListenerAndPacket;handle()V"))
    private void atlas$between(CallbackInfo ci) {
        Pump.beat();
    }
}
