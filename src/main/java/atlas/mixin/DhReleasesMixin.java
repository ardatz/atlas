package atlas.mixin;

import atlas.Pump;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** The list of Distant Horizons' releases: fetched and read as one piece. */
@Pseudo
@Mixin(targets = "com.seibel.distanthorizons.core.jar.installer.ModrinthGetter", remap = false)
public abstract class DhReleasesMixin {
    @WrapMethod(method = "init", remap = false, require = 0)
    private static boolean atlas$elsewhere(Operation<Boolean> original) {
        try {
            return Pump.away(original::call);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            return false;
        }
    }
}
