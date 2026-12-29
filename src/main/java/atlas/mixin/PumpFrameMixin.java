package atlas.mixin;

import atlas.Atlas;
import atlas.Pump;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class PumpFrameMixin {
    @Shadow
    public ClientLevel level;

    @Shadow
    public abstract void setScreenAndShow(Screen screen);

    @Shadow
    public abstract boolean isLocalServer();

    @Inject(method = "renderFrame", at = @At("HEAD"))
    private void atlas$frameBegins(boolean advance, CallbackInfo ci) {
        Pump.begin();
    }

    @Inject(method = "renderFrame", at = @At("RETURN"))
    private void atlas$frameEnds(boolean advance, CallbackInfo ci) {
        Pump.end();
    }

    /** The game first takes the world apart and only then says so; other way round there is something to look at. */
    @Inject(method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;ZZ)V", at = @At("HEAD"))
    private void atlas$sayFirst(Screen screen, boolean keepPacks, boolean stopSound, CallbackInfo ci) {
        Minecraft mc = (Minecraft) (Object) this;
        if (!Atlas.off() && this.level != null && mc.isSameThread() && mc.gui.overlay() == null) {
            setScreenAndShow(isLocalServer() ? new GenericMessageScreen(Gui.SAVING_LEVEL) : screen);
        }
    }
}
