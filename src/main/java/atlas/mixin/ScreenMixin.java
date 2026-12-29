package atlas.mixin;

import atlas.Atlas;
import atlas.Backdrop;
import atlas.Room;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Panorama, blur and the dark texture give way to the living world. */
@Mixin(Screen.class)
public abstract class ScreenMixin {
    @Shadow
    public int width;
    @Shadow
    public int height;
    @Unique
    private long atlas$drawn;

    @Unique
    private void atlas$back(GuiGraphicsExtractor g) {
        long f = atlas.Motion.frameId();
        if (this.atlas$drawn != f) {
            this.atlas$drawn = f;
            Backdrop.screen(g, (Screen) (Object) this, this.width, this.height, atlas.Slab.mouseX(), atlas.Slab.mouseY());
        }
    }

    @Inject(method = {"extractPanorama", "extractBlurredBackground", "extractMenuBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", "extractTransparentBackground"},
            at = @At("HEAD"), cancellable = true)
    private void atlas$world(CallbackInfo ci) {
        if (!Atlas.off()) {
            ci.cancel();
        }
    }

    @Inject(method = "extractMenuBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIII)V", at = @At("HEAD"), cancellable = true)
    private void atlas$noTexture(CallbackInfo ci) {
        if (!Atlas.off()) {
            ci.cancel();
        }
    }

    @Inject(method = "extractBackground", at = @At("HEAD"))
    private void atlas$backdrop(GuiGraphicsExtractor g, int mouseX, int mouseY, float a, CallbackInfo ci) {
        if (!Atlas.off() && !((Object) this instanceof Room)) {
            atlas$back(g);
        }
    }

    /** Other mods' screens that draw a background of their own still get the shade that makes their words readable. */
    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/Screen;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"))
    private void atlas$shade(GuiGraphicsExtractor g, int mouseX, int mouseY, float a, CallbackInfo ci) {
        Screen s = (Screen) (Object) this;
        if (this.atlas$drawn != atlas.Motion.frameId() && !(s instanceof Room) && Backdrop.covers(s)
                && net.minecraft.client.Minecraft.getInstance().level != null && s.getClass().getName().contains("clothconfig")) {
            atlas$back(g);
            g.nextStratum();
        }
    }

    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("RETURN"))
    private void atlas$debris(GuiGraphicsExtractor g, int mouseX, int mouseY, float a, CallbackInfo ci) {
        if (!Atlas.off()) {
            g.nextStratum();
            atlas.Debris.draw(g);
        }
    }
}
