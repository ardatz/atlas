package atlas.mixin;

import atlas.Atlas;
import atlas.Debris;
import atlas.Doors;
import atlas.Motion;
import atlas.Slab;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public abstract class GuiMixin {
    @Shadow
    private Minecraft minecraft;
    @Shadow
    private boolean clientLevelTeardownInProgress;
    @Shadow
    private Screen screen;

    /** Every screen that has an Atlas version is replaced on its way in, whoever opened it. */
    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
    private Screen atlas$door(Screen next) {
        if (Atlas.off() || this.minecraft == null) {
            return next;
        }
        Screen now = this.screen;
        boolean way = atlas.Voyage.portal();
        Screen out = Doors.open(next, now, this.minecraft.level == null && !this.clientLevelTeardownInProgress);
        // nothing falls apart on the way through a portal
        if (now != out && now != null && !way && !atlas.Voyage.portal()) {
            Debris.shatter();
        }
        return out;
    }

    @Inject(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;applyCursor(Lcom/mojang/blaze3d/platform/Window;)V"))
    private void atlas$last(DeltaTracker delta, boolean level, boolean loaded, CallbackInfo ci, @com.llamalad7.mixinextras.sugar.Local net.minecraft.client.gui.GuiGraphicsExtractor g) {
        if (!Atlas.off() && !atlas.Pump.bare()) {
            g.nextStratum();
            atlas.world.Arrival.draw(g);
            atlas.Shards.draw(g);
            if (this.screen == null) {
                Debris.draw(g);
            }
        }
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void atlas$frame(DeltaTracker delta, boolean level, boolean loaded, CallbackInfo ci) {
        Motion.frame();
        var window = this.minecraft.getWindow();
        float w = window.getGuiScaledWidth();
        float h = window.getGuiScaledHeight();
        boolean cursor = !this.minecraft.mouseHandler.isMouseGrabbed();
        float mx = cursor ? (float) (this.minecraft.mouseHandler.xpos() * w / Math.max(1, window.getScreenWidth())) : w * 0.5f;
        float my = cursor ? (float) (this.minecraft.mouseHandler.ypos() * h / Math.max(1, window.getScreenHeight())) : h * 0.4f;
        Slab.light(mx, my, w, h, cursor ? 1.0f : 0.0f);
    }
}
