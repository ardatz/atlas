package atlas.mixin;

import atlas.Pump;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

import java.io.File;
import java.io.IOException;
import java.security.MessageDigest;

/** Distant Horizons reads its whole file to compare it with the newest release. */
@Pseudo
@Mixin(targets = "com.seibel.distanthorizons.core.jar.JarUtils", remap = false)
public abstract class DhChecksumMixin {
    @WrapMethod(method = "getFileChecksum", remap = false, require = 0)
    private static String atlas$elsewhere(MessageDigest digest, File file, Operation<String> original) throws IOException {
        try {
            return Pump.away(() -> original.call(digest, file));
        } catch (RuntimeException | IOException e) {
            throw e;
        } catch (Exception e) {
            throw new IOException(e);
        }
    }
}
