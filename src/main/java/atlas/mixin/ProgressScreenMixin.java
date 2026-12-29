package atlas.mixin;

import atlas.Atlas;
import atlas.Voyage;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ProgressScreen.class)
public abstract class ProgressScreenMixin extends Screen {
    @Shadow
    private Component header;
    @Shadow
    private Component stage;
    @Shadow
    private int progress;
    @Shadow
    private boolean stop;

    private ProgressScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void atlas$voyage(GuiGraphicsExtractor g, int mouseX, int mouseY, float a, CallbackInfo ci) {
        if (Atlas.off() || this.stop) {
            return;
        }
        String text = this.header == null ? "" : this.header.getString();
        if (this.stage != null) {
            text = text.isEmpty() ? this.stage.getString() : text + "   " + this.stage.getString();
        }
        Voyage.draw(g, this.width, this.height, this.progress > 0 ? this.progress / 100.0f : -1, text, false);
        ci.cancel();
    }

    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true, require = 0)
    private void atlas$noBackground(CallbackInfo ci) {
        if (!Atlas.off()) {
            ci.cancel();
        }
    }
}
