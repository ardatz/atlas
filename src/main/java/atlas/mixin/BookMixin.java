package atlas.mixin;

import atlas.Books;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.client.gui.screens.inventory.BookSignScreen;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Reading, writing and signing, and with reading the lectern: the book opens, turns its pages and closes. */
@Mixin({BookViewScreen.class, BookEditScreen.class, BookSignScreen.class})
public abstract class BookMixin {
    @WrapOperation(method = "extractBackground", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIII)V"))
    private void atlas$paper(GuiGraphicsExtractor g, RenderPipeline pipeline, Identifier picture, int x, int y, float u, float v, int w, int h, int tw, int th,
                             Operation<Void> original) {
        Screen self = (Screen) (Object) this;
        Books.frame(self, self instanceof BookPageAccessor p ? p.atlas$page() : self instanceof BookEditPageAccessor e ? e.atlas$page() : 0);
        Books.enter(g, self);
        original.call(g, pipeline, picture, x, y, u, v, w, h, tw, th);
        g.pose().popMatrix();
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void atlas$enter(GuiGraphicsExtractor g, int mouseX, int mouseY, float a, CallbackInfo ci) {
        Books.enter(g, (Screen) (Object) this);
    }

    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void atlas$leave(GuiGraphicsExtractor g, int mouseX, int mouseY, float a, CallbackInfo ci) {
        Books.over(g, (Screen) (Object) this);
        g.pose().popMatrix();
    }
}
