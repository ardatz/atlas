package atlas.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** It also asks for a full memory clean-up then and waits for it. Asking is enough. */
@Pseudo
@Mixin(targets = "com.seibel.distanthorizons.core.api.internal.SharedApi", remap = false)
public abstract class DhCleanupMixin {
    @Redirect(method = "setDhWorld", at = @At(value = "INVOKE", target = "Ljava/lang/System;gc()V"), remap = false, require = 0)
    private static void atlas$later() {
        Thread t = new Thread(System::gc, "Atlas-cleanup");
        t.setDaemon(true);
        t.start();
    }
}
