package atlas.mixin;

import atlas.Atlas;
import atlas.Voyage;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ConnectScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;

@Mixin(ConnectScreen.class)
public class ConnectScreenMixin {
    @Redirect(method = "extractRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;centeredText(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V"))
    private void atlas$status(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int color) {
        if (Atlas.off()) {
            g.centeredText(font, text, x, y, color);
        } else {
            ConnectScreen s = (ConnectScreen) (Object) this;
            Voyage.words(g, s.width, s.height - 34, -1, text.getString());
        }
    }
}
