package atlas.mixin;

import atlas.Atlas;
import atlas.Feel;
import atlas.Paints;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.resources.Identifier;

@Mixin(EditBox.class)
public class EditBoxMixin {
    @Redirect(method = "extractWidgetRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
    private void atlas$field(GuiGraphicsExtractor g, RenderPipeline pipeline, Identifier sprite, int x, int y, int w, int h) {
        if (Atlas.off()) {
            g.blitSprite(pipeline, sprite, x, y, w, h);
            return;
        }
        EditBox box = (EditBox) (Object) this;
        Feel f = Paints.feel(box);
        f.step(x, y, box.isHovered(), box.isActive());
        Paints.field(g, f, x, y, w, h, box.isFocused(), box.isActive());
    }
}
