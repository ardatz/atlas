package atlas.mixin;

import atlas.Atlas;
import atlas.Play;
import atlas.Side;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.contextualbar.ContextualBar;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.scores.Objective;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public abstract class HudMixin {
    @Shadow
    @Final
    private Minecraft minecraft;
    @Shadow
    private Component overlayMessageString;
    @Shadow
    private int overlayMessageTime;
    @Shadow
    private boolean animateOverlayMessageColor;
    @Shadow
    private int toolHighlightTimer;
    @Shadow
    private ItemStack lastToolHighlight;
    @Shadow
    private int titleTime;
    @Shadow
    private Component title;
    @Shadow
    private Component subtitle;
    @Shadow
    private int titleFadeInTime;
    @Shadow
    private int titleStayTime;
    @Shadow
    private int titleFadeOutTime;

    @Shadow
    private boolean canRenderCrosshairForSpectator(net.minecraft.world.phys.HitResult hit) {
        throw new AssertionError();
    }

    /** While its pieces are being moved, that screen draws them; settings are not drawn over them. */
    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void atlas$apart(GuiGraphicsExtractor g, DeltaTracker delta, CallbackInfo ci) {
        if (this.minecraft.gui.screen() instanceof atlas.HudEditor || atlas.Backdrop.covered()) {
            ci.cancel();
        }
    }

    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void atlas$bookGoes(GuiGraphicsExtractor g, DeltaTracker delta, CallbackInfo ci) {
        atlas.Books.after(g);
    }

    /** The first drawing of the game screen takes long, too; it happens behind the resting loading picture. */
    @com.llamalad7.mixinextras.injector.ModifyExpressionValue(method = "extractRenderState", require = 0,
            at = @At(value = "CONSTANT", args = "classValue=net/minecraft/client/gui/screens/LevelLoadingScreen", ordinal = 0))
    private boolean atlas$behindTheCurtain(boolean loading) {
        return loading && !atlas.Curtain.closing();
    }

    @Inject(method = "extractItemHotbar", at = @At("HEAD"), cancellable = true)
    private void atlas$belt(GuiGraphicsExtractor g, DeltaTracker delta, CallbackInfo ci) {
        if (!Atlas.off() && Atlas.Set.HOTBAR.on()) {
            Play.belt(g, delta);
            if (Atlas.Set.DURABILITY.on()) {
                Play.durability(g);
            }
            ci.cancel();
        }
    }

    @Inject(method = "extractPlayerHealth", at = @At("HEAD"), cancellable = true)
    private void atlas$vitals(GuiGraphicsExtractor g, CallbackInfo ci) {
        if (!Atlas.off() && Atlas.Set.VITALS.on()) {
            Play.vitals(g);
            ci.cancel();
        }
    }

    @Inject(method = "extractVehicleHealth", at = @At("HEAD"), cancellable = true)
    private void atlas$mount(CallbackInfo ci) {
        if (!Atlas.off() && Atlas.Set.VITALS.on() && this.minecraft.gameMode.canHurtPlayer()) {
            ci.cancel();
        }
    }

    @Redirect(method = "extractHotbarAndDecorations", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/contextualbar/ContextualBar;extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V"))
    private void atlas$line(ContextualBar bar, GuiGraphicsExtractor g, DeltaTracker delta) {
        if (Atlas.off() || !Atlas.Set.HOTBAR.on()) {
            bar.extractBackground(g, delta);
        } else if (this.minecraft.gameMode.getPlayerMode() != GameType.SPECTATOR) {
            Play.experience(g);
        }
    }

    @Redirect(method = "extractHotbarAndDecorations", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/contextualbar/ContextualBar;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V"))
    private void atlas$noBar(ContextualBar bar, GuiGraphicsExtractor g, DeltaTracker delta) {
        if (Atlas.off() || !Atlas.Set.HOTBAR.on()) {
            bar.extractRenderState(g, delta);
        }
    }

    @Redirect(method = "extractHotbarAndDecorations", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/contextualbar/ContextualBar;extractExperienceLevel(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;I)V"))
    private void atlas$noLevel(GuiGraphicsExtractor g, Font font, int level) {
        if (Atlas.off() || !Atlas.Set.HOTBAR.on()) {
            ContextualBar.extractExperienceLevel(g, font, level);
        }
    }

    @Inject(method = "extractSelectedItemName", at = @At("HEAD"), cancellable = true)
    private void atlas$name(GuiGraphicsExtractor g, CallbackInfo ci) {
        if (!Atlas.off() && Atlas.Set.HOTBAR.on()) {
            Play.itemName(g, this.toolHighlightTimer, this.lastToolHighlight);
            ci.cancel();
        }
    }

    @org.spongepowered.asm.mixin.Unique
    private static final net.minecraft.resources.Identifier atlas$CROSS = net.minecraft.resources.Identifier.withDefaultNamespace("hud/crosshair");

    @Inject(method = "extractCrosshair", at = @At("HEAD"), cancellable = true)
    private void atlas$crosshair(GuiGraphicsExtractor g, DeltaTracker delta, CallbackInfo ci) {
        if (Atlas.off()) {
            return;
        }
        if (!atlas.Backdrop.covers(this.minecraft.gui.screen())) {
            Play.horizon(g, delta.getGameTimeDeltaPartialTick(false));
        }
        Play.info(g);
        float cx = g.guiWidth() * 0.5f;
        float cy = g.guiHeight() * 0.5f;
        boolean beside = atlas.world.Flight.shoulder();
        if (beside) {
            net.minecraft.client.Camera cam = this.minecraft.gameRenderer.mainCamera();
            net.minecraft.world.phys.Vec3 d = atlas.world.Flight.mark().subtract(cam.position());
            org.joml.Vector4f at = cam.getViewRotationProjectionMatrix(new org.joml.Matrix4f()).transform(new org.joml.Vector4f((float) d.x, (float) d.y, (float) d.z, 1));
            beside = at.w > 0.05f; // else it is behind the view
            if (beside) {
                cx *= 1 + at.x / at.w;
                cy *= 1 - at.y / at.w;
            }
        }
        if (!Atlas.Set.CROSSHAIR.on() && beside && this.minecraft.gui.screen() == null) { // the game has none to show here
            g.nextStratum();
            g.pose().pushMatrix();
            g.pose().translate(cx - 7.5f, cy - 7.5f);
            g.blitSprite(net.minecraft.client.renderer.RenderPipelines.CROSSHAIR, atlas$CROSS, 0, 0, 15, 15);
            g.pose().popMatrix();
        }
        if (!Atlas.Set.CROSSHAIR.on() || this.minecraft.debugEntries.isCurrentlyEnabled(net.minecraft.client.gui.components.debug.DebugScreenEntries.THREE_DIMENSIONAL_CROSSHAIR)) {
            return;
        }
        boolean seen = (beside || this.minecraft.options.getCameraType().isFirstPerson() && atlas.world.Flight.settled())
                && (this.minecraft.gameMode.getPlayerMode() != GameType.SPECTATOR || this.canRenderCrosshairForSpectator(this.minecraft.hitResult))
                && (this.minecraft.gui.screen() == null || !(this.minecraft.gui.screen() instanceof atlas.Room));
        g.nextStratum();
        Play.crosshair(g, seen, cx, cy);
        ci.cancel();
    }

    @Inject(method = "extractEffects", at = @At("HEAD"), cancellable = true)
    private void atlas$effects(GuiGraphicsExtractor g, DeltaTracker delta, CallbackInfo ci) {
        if (!Atlas.off() && Atlas.Set.EFFECTS.on()) {
            if (!atlas.Backdrop.covers(this.minecraft.gui.screen()) && (this.minecraft.gui.screen() == null || !this.minecraft.gui.screen().showsActiveEffects())) {
                Play.effects(g);
            }
            ci.cancel();
        }
    }

    @Inject(method = "extractOverlayMessage", at = @At("HEAD"), cancellable = true)
    private void atlas$message(GuiGraphicsExtractor g, DeltaTracker delta, CallbackInfo ci) {
        if (!Atlas.off() && Atlas.Set.HOTBAR.on()) {
            g.nextStratum();
            Play.message(g, this.overlayMessageString, this.overlayMessageTime - delta.getGameTimeDeltaPartialTick(false), this.animateOverlayMessageColor);
            ci.cancel();
        }
    }

    @Inject(method = "extractTitle", at = @At("HEAD"), cancellable = true)
    private void atlas$title(GuiGraphicsExtractor g, DeltaTracker delta, CallbackInfo ci) {
        if (Atlas.off()) {
            return;
        }
        float t = this.titleTime - delta.getGameTimeDeltaPartialTick(false);
        float a = this.title == null || this.titleTime <= 0 ? 0 : 1;
        if (this.titleTime > this.titleFadeOutTime + this.titleStayTime) {
            a = (this.titleFadeInTime + this.titleStayTime + this.titleFadeOutTime - t) / Math.max(1, this.titleFadeInTime);
        } else if (this.titleTime <= this.titleFadeOutTime) {
            a = t / Math.max(1, this.titleFadeOutTime);
        }
        g.nextStratum();
        Play.title(g, this.titleTime > 0 ? this.title : null, this.subtitle, atlas.Motion.clamp01(a));
        ci.cancel();
    }

    @Inject(method = "displayScoreboardSidebar", at = @At("HEAD"), cancellable = true)
    private void atlas$sidebar(GuiGraphicsExtractor g, Objective objective, CallbackInfo ci) {
        if (!Atlas.off() && Atlas.Set.SIDEBAR.on()) {
            Side.board(g, objective);
            ci.cancel();
        }
    }

    @Inject(method = "extractDebugOverlay", at = @At("HEAD"), cancellable = true)
    private void atlas$noLettersYet(CallbackInfo ci) {
        if (atlas.Pump.bare()) {
            ci.cancel();
        }
    }
}
