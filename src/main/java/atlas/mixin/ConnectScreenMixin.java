package atlas.mixin;

import atlas.Atlas;
import atlas.Voyage;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.TransferState;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.Button;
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
            Voyage.words(g, s.width, s.height, -1, text.getString());
        }
    }

    /** However a connection is begun, from the list, by address or because a server sends you on. */
    @Inject(method = "startConnecting", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;setScreen(Lnet/minecraft/client/gui/screens/Screen;)V"))
    private static void atlas$way(Screen parent, Minecraft minecraft, ServerAddress address, ServerData data, boolean quick, TransferState transfer, CallbackInfo ci) {
        Voyage.toServer(data.name == null || data.name.isBlank() ? data.ip : data.name);
    }

    /** In the corner, where it does not stand on the way to the portal. */
    @Inject(method = "init", at = @At("TAIL"))
    private void atlas$below(CallbackInfo ci) {
        ConnectScreen s = (ConnectScreen) (Object) this;
        if (!Atlas.off()) {
            for (var c : s.children()) {
                if (c instanceof Button b) {
                    b.setRectangle(90, 20, s.width - 102, s.height - (s.width < 480 ? 62 : 32));
                }
            }
        }
    }
}
