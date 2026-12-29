package atlas.mixin;

import atlas.Pump;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

import java.net.URL;

/** Distant Horizons looks for updates before the title screen appears, and the game stands still until the web answers. */
@Pseudo
@Mixin(targets = "com.seibel.distanthorizons.core.jar.installer.WebDownloader", remap = false)
public abstract class DhWebMixin {
    @WrapMethod(method = "downloadAsString", remap = false, require = 0)
    private static String atlas$elsewhere(URL url, Operation<String> original) throws Exception {
        return Pump.away(() -> original.call(url));
    }
}
