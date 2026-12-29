package atlas.mixin;

import atlas.Pump;
import net.minecraft.client.Minecraft;
import net.minecraft.util.thread.BlockableEventLoop;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The client's queue of work: a loading screen may move between two tasks and while the queue is empty. */
@Mixin(BlockableEventLoop.class)
public abstract class PumpTasksMixin {
    @Inject(method = "waitForTasks", at = @At("HEAD"))
    private void atlas$idle(CallbackInfo ci) {
        if ((Object) this instanceof Minecraft) {
            Pump.beat();
        }
    }

    @Inject(method = "doRunTask", at = @At("RETURN"))
    private void atlas$done(CallbackInfo ci) {
        if ((Object) this instanceof Minecraft) {
            Pump.beat();
        }
    }
}
