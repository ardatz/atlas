package atlas.mixin;

import atlas.Pump;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Between starting the server, connecting to it and saying hello. */
@Mixin(Minecraft.class)
public abstract class PumpWorldMixin {
    @Inject(method = "doWorldLoad", at = {
            @At(value = "INVOKE", target = "Lnet/minecraft/network/Connection;connectToLocalServer(Ljava/net/SocketAddress;)Lnet/minecraft/network/Connection;"),
            @At(value = "INVOKE", target = "Lnet/minecraft/network/Connection;initiateServerboundPlayConnection(Ljava/lang/String;ILnet/minecraft/network/protocol/login/ClientLoginPacketListener;)V"),
            @At(value = "INVOKE", target = "Lnet/minecraft/client/server/IntegratedServer;createChunkLoadStatusView(I)Lnet/minecraft/server/level/progress/ChunkLoadStatusView;")}, require = 0)
    private void atlas$between(CallbackInfo ci) {
        Pump.beat();
    }
}
