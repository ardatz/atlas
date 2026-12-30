package atlas.mixin;

import atlas.Atlas;
import atlas.Intro;
import atlas.Motion;
import atlas.stage.Stage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LoadingOverlay.class)
public class LoadingOverlayMixin {
    @Shadow
    @Final
    private Minecraft minecraft;
    @Shadow
    @Final
    private ReloadInstance reload;
    @Shadow
    @Final
    private boolean fadeIn;
    @Shadow
    private long fadeOutStart;
    @Shadow
    private long fadeInStart;

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void atlas$intro(GuiGraphicsExtractor g, int mouseX, int mouseY, float a, CallbackInfo ci) {
        if (Atlas.off()) {
            return;
        }
        ci.cancel();
        if (atlas.Journey.travelling()) { // a server's own resource pack: the way there goes on
            this.fadeInStart = 0;
            atlas.Pump.cover(this.fadeOutStart > -1L ? null : (LoadingOverlay) (Object) this);
            if (this.fadeOutStart > -1L) {
                atlas.Pump.past((LoadingOverlay) (Object) this);
                this.minecraft.gui.setOverlay(null);
            }
            atlas.Journey.scene(g, g.guiWidth(), g.guiHeight(), false);
            return;
        }
        long now = Util.getMillis();
        if (this.fadeIn && this.fadeInStart == -1L) {
            this.fadeInStart = now;
        }
        float in = this.fadeIn && !Motion.none() ? Motion.clamp01((now - this.fadeInStart) / 260.0f) : 1.0f;
        boolean done = this.fadeOutStart > -1L;
        float out = done ? Motion.none() ? 1.0f : Motion.clamp01((now - this.fadeOutStart) / 450.0f) : 0.0f;
        atlas.Pump.cover(!done && in >= 1.0f ? (LoadingOverlay) (Object) this : null);
        if (done) {
            atlas.Pump.past((LoadingOverlay) (Object) this);
            atlas.Warm.start();
            Stage.prepare();
        }
        if ((done || in < 1.0f) && this.minecraft.gui.screen() != null) {
            this.minecraft.gui.screen().extractRenderStateWithTooltipAndSubtitles(g, done ? -1000 : mouseX, done ? -1000 : mouseY, a);
        }
        g.nextStratum();
        Intro.draw(g, done ? 1.0f : this.reload.getActualProgress() * 0.96f, in * (1.0f - out));
        if (out >= 1.0f) {
            this.minecraft.gui.setOverlay(null);
        }
    }
}
