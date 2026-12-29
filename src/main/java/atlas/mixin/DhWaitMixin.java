package atlas.mixin;

import atlas.Pump;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

import java.util.concurrent.TimeUnit;

/** Distant Horizons waits up to five seconds for its threads when a world is left. */
@Pseudo
@Mixin(targets = "com.seibel.distanthorizons.core.util.threading.PriorityTaskPicker$Executor", remap = false)
public abstract class DhWaitMixin {
    @WrapMethod(method = "awaitTermination", remap = false, require = 0)
    private boolean atlas$keepDrawing(long time, TimeUnit unit, Operation<Boolean> original) {
        long end = System.nanoTime() + unit.toNanos(time);
        while (true) {
            long left = end - System.nanoTime();
            if (left <= 4_000_000L) {
                return original.call(Math.max(0, left), TimeUnit.NANOSECONDS);
            }
            if (original.call(4L, TimeUnit.MILLISECONDS)) {
                return true;
            }
            Pump.beat();
        }
    }
}
