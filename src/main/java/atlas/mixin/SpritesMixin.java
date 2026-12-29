package atlas.mixin;

import atlas.Sprites;
import atlas.Tips;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(GuiGraphicsExtractor.class)
public class SpritesMixin {
    @Inject(method = "blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIII)V", at = @At("HEAD"), cancellable = true)
    private void atlas$sprite(RenderPipeline pipeline, Identifier id, int x, int y, int w, int h, int color, CallbackInfo ci) {
        if (Sprites.paint((GuiGraphicsExtractor) (Object) this, id, x, y, w, h, color)) {
            ci.cancel();
        }
    }

    @Inject(method = "blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIIIIII)V", at = @At("HEAD"), cancellable = true)
    private void atlas$part(RenderPipeline pipeline, Identifier id, int fullW, int fullH, int u, int v, int x, int y, int w, int h, CallbackInfo ci) {
        if (Sprites.part((GuiGraphicsExtractor) (Object) this, id, fullW, fullH, u, v, x, y, w, h)) {
            ci.cancel();
        }
    }

    @Inject(method = "innerBlit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIIFFFFI)V", at = @At("HEAD"), cancellable = true)
    private void atlas$picture(RenderPipeline pipeline, Identifier id, int x0, int x1, int y0, int y1, float u0, float u1, float v0, float v1, int color,
                               CallbackInfo ci) {
        if (Sprites.picture((GuiGraphicsExtractor) (Object) this, id, x0, y0, x1, y1, u0, v0)) {
            ci.cancel();
        }
    }

    @ModifyVariable(method = "text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V", at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private int atlas$ink(int color) {
        return Sprites.ink(color);
    }

    @Inject(method = "tooltip", at = @At("HEAD"))
    private void atlas$tip(Font font, List<ClientTooltipComponent> lines, int x, int y, ClientTooltipPositioner positioner, Identifier style, boolean space, CallbackInfo ci) {
        Tips.begin((GuiGraphicsExtractor) (Object) this, font, lines, x, y);
    }

    @Inject(method = "tooltip", at = @At("RETURN"))
    private void atlas$tipEnd(Font font, List<ClientTooltipComponent> lines, int x, int y, ClientTooltipPositioner positioner, Identifier style, boolean space, CallbackInfo ci) {
        ((GuiGraphicsExtractor) (Object) this).pose().popMatrix();
    }

    /** Numbers small enough to leave the item itself in view. */
    @Inject(method = "itemCount", at = @At("HEAD"))
    private void atlas$small(Font font, net.minecraft.world.item.ItemStack stack, int x, int y, String text, CallbackInfo ci) {
        var pose = ((GuiGraphicsExtractor) (Object) this).pose();
        pose.pushMatrix();
        if (!atlas.Atlas.off()) {
            pose.translate(x + 17.3f, y + 17.5f);
            pose.scale(0.76f, 0.76f);
            pose.translate(-x - 17, -y - 17);
        }
    }

    @Inject(method = "itemCount", at = @At("RETURN"))
    private void atlas$smallEnd(CallbackInfo ci) {
        ((GuiGraphicsExtractor) (Object) this).pose().popMatrix();
    }
}
