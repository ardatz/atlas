package atlas.mixin;

import atlas.Atlas;
import atlas.Paints;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractScrollArea;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractScrollArea.class)
public abstract class AbstractScrollAreaMixin {
    @Shadow
    private boolean scrolling;

    @Shadow
    protected abstract boolean scrollable();

    @Shadow
    protected abstract int scrollBarX();

    @Shadow
    public abstract int scrollBarY();

    @Shadow
    protected abstract int scrollerHeight();

    @Shadow
    public abstract int scrollbarWidth();

    @Shadow
    protected abstract boolean isOverScrollbar(double x, double y);

    @Inject(method = "extractScrollbar", at = @At("HEAD"), cancellable = true)
    private void atlas$bar(GuiGraphicsExtractor g, int mouseX, int mouseY, CallbackInfo ci) {
        if (Atlas.off()) {
            return;
        }
        AbstractScrollArea self = (AbstractScrollArea) (Object) this;
        if (this.scrollable()) {
            boolean over = this.isOverScrollbar(mouseX, mouseY);
            Paints.scrollbar(g, this.scrollBarX(), self.getY(), this.scrollbarWidth(), self.getHeight(), this.scrollBarY(),
                    this.scrollerHeight(), this.scrolling || over);
            if (over) {
                g.requestCursor(this.scrolling ? CursorTypes.RESIZE_NS : CursorTypes.POINTING_HAND);
            }
        }
        ci.cancel();
    }
}
