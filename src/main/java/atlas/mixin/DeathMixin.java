package atlas.mixin;

import atlas.Atlas;
import atlas.Talk;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DeathScreen.class)
public abstract class DeathMixin extends Screen {
    @Shadow
    @Final
    private Component causeOfDeath;
    @Shadow
    @Final
    private Component deathScore;

    private DeathMixin(Component title) {
        super(title);
    }

    @Inject(method = "extractDeathBackground", at = @At("HEAD"), cancellable = true)
    private static void atlas$dusk(GuiGraphicsExtractor g, int width, int height, CallbackInfo ci) {
        if (!Atlas.off()) {
            Talk.dusk(g, width, height);
            ci.cancel();
        }
    }

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/DeathScreen;visitText(Lnet/minecraft/client/gui/ActiveTextCollector;)V"))
    private void atlas$words(DeathScreen self, ActiveTextCollector to, Operation<Void> original, GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        if (Atlas.off()) {
            original.call(self, to);
        } else {
            Talk.death(g, this.font, this.width, this.height, this.title, this.causeOfDeath, this.deathScore);
        }
    }
}
