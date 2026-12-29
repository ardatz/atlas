package atlas.mixin;

import atlas.Atlas;
import atlas.Motion;
import atlas.Paints;
import atlas.Slab;
import atlas.Type;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractStringWidget;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The name of a screen is written large and heavy, and drops in. */
@Mixin(AbstractStringWidget.class)
public class TitleTextMixin {
    @Unique
    private float atlas$born = -1;

    @Inject(method = "extractWidgetRenderState", at = @At("HEAD"), cancellable = true)
    private void atlas$title(GuiGraphicsExtractor g, int mouseX, int mouseY, float a, CallbackInfo ci) {
        AbstractWidget self = (AbstractWidget) (Object) this;
        Screen s = Minecraft.getInstance().gui.screen();
        if (Atlas.off() || s == null || self.getY() > 40 || self.getHeight() > 14 || !s.getTitle().equals(self.getMessage())) {
            return;
        }
        if (this.atlas$born < 0) {
            this.atlas$born = Motion.time();
        }
        String text = self.getMessage().getString();
        float t = Motion.reduced() ? 1 : Motion.outBack((Motion.time() - this.atlas$born) / 0.35f);
        // where a search box stands beside the name, the name ends where it always did
        boolean beside = s.children().stream().anyMatch(c -> c instanceof net.minecraft.client.gui.components.EditBox e && Math.abs(e.getY() - self.getY()) < 12
                && e.getX() >= self.getX());
        float scale = Math.min(self.getY() < 8 ? 1.25f : 1.7f, (s.width - 20) / Math.max(1, Type.heavyWidth(text, 1)));
        float x = beside ? self.getX() + self.getWidth() - Type.heavyWidth(text, scale) - 4 : self.getX() + self.getWidth() * 0.5f - Type.heavyWidth(text, scale) * 0.5f;
        Type.heavy(g, text, Math.max(4, x), self.getY() + self.getHeight() * 0.5f - 3.7f * scale - (1 - t) * 16, scale, Slab.alpha(Paints.TEXT, Motion.clamp01(t)));
        ci.cancel();
    }
}
