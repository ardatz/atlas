package atlas.mixin;

import atlas.Atlas;
import atlas.Voyage;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelLoadingScreen.class)
public abstract class LevelLoadingScreenMixin extends Screen {
    @Shadow
    private LevelLoadTracker loadTracker;
    @Shadow
    private LevelLoadingScreen.Reason reason;

    private LevelLoadingScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void atlas$voyage(GuiGraphicsExtractor g, int mouseX, int mouseY, float a, CallbackInfo ci) {
        if (Atlas.off()) {
            return;
        }
        atlas.Curtain.frame();
        float p = atlas.Curtain.closing() ? 1.0f : this.loadTracker.hasProgress() ? this.loadTracker.serverProgress() : -1.0f;
        Voyage.draw(g, this.width, this.height, p, Component.translatable("multiplayer.downloadingTerrain").getString(),
                this.reason == LevelLoadingScreen.Reason.NETHER_PORTAL);
        ci.cancel();
    }

    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void atlas$noBackground(CallbackInfo ci) {
        if (!Atlas.off()) {
            ci.cancel();
        }
    }
}
