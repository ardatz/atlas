package atlas.mixin;

import atlas.Atlas;
import atlas.Rows;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.screens.achievement.StatsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSelectionList.class)
public abstract class ListMixin {
    @Unique
    private final Rows.State atlas$rows = new Rows.State();

    @Inject(method = "extractListBackground", at = @At("HEAD"), cancellable = true)
    private void atlas$floor(GuiGraphicsExtractor g, CallbackInfo ci) {
        if (!Atlas.off()) {
            Rows.floor(g, (AbstractSelectionList<?>) (Object) this, this.atlas$rows);
            ci.cancel();
        }
    }

    /** The statistics have no background of their own. */
    @Inject(method = "extractWidgetRenderState", at = @At("HEAD"))
    private void atlas$bare(GuiGraphicsExtractor g, int mouseX, int mouseY, float a, CallbackInfo ci) {
        if (!Atlas.off() && Minecraft.getInstance().gui.screen() instanceof StatsScreen) {
            Rows.floor(g, (AbstractSelectionList<?>) (Object) this, this.atlas$rows);
        }
    }

    @Inject(method = "extractSelection", at = @At("HEAD"), cancellable = true)
    private void atlas$selection(GuiGraphicsExtractor g, AbstractSelectionList.Entry<?> e, int color, CallbackInfo ci) {
        if (!Atlas.off()) {
            Rows.chosen(g, this.atlas$rows, e.getX(), e.getY(), e.getWidth(), e.getHeight());
            ci.cancel();
        }
    }

    @WrapOperation(method = "extractListItems", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/AbstractSelectionList;extractItem(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIFLnet/minecraft/client/gui/components/AbstractSelectionList$Entry;)V"))
    private void atlas$row(AbstractSelectionList<?> self, GuiGraphicsExtractor g, int mouseX, int mouseY, float a, AbstractSelectionList.Entry<?> e, Operation<Void> original) {
        if (Atlas.off()) {
            original.call(self, g, mouseX, mouseY, a, e);
            return;
        }
        g.pose().pushMatrix();
        g.pose().translate(0, Rows.offset(this.atlas$rows, e.getY() - self.getY()));
        original.call(self, g, mouseX, mouseY, a, e);
        g.pose().popMatrix();
    }
}
