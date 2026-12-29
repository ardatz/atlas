package atlas.mixin;

import atlas.Talk;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(ChatComponent.class)
public abstract class ChatMixin {
    @Shadow
    private List<GuiMessage.Line> trimmedMessages;
    @Shadow
    private int chatScrollbarPos;

    @Shadow
    private int getWidth() {
        throw new AssertionError();
    }

    @Shadow
    private int getHeight() {
        throw new AssertionError();
    }

    @Shadow
    private double getScale() {
        throw new AssertionError();
    }

    @Inject(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V", at = @At("RETURN"))
    private void atlas$said(CallbackInfo ci) {
        if (this.chatScrollbarPos == 0 && !this.trimmedMessages.isEmpty()) {
            int n = 1;
            while (n < this.trimmedMessages.size() && n < 5 && !this.trimmedMessages.get(n).endOfEntry()) {
                n++;
            }
            Talk.said(n);
        }
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;IIILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V",
            at = @At(value = "INVOKE", target = "Lorg/joml/Matrix3x2fStack;pushMatrix()Lorg/joml/Matrix3x2fStack;", shift = At.Shift.AFTER, remap = false))
    private void atlas$rise(GuiGraphicsExtractor g, Font font, int ticks, int mouseX, int mouseY, ChatComponent.DisplayMode mode, boolean cursor, CallbackInfo ci) {
        if (Talk.on()) {
            Talk.place(g, (float) (this.getWidth() + 8 * this.getScale()), (float) (Math.min(this.getHeight() / this.getScale(), this.trimmedMessages.size() * (int) (9 * (Minecraft.getInstance().options.chatLineSpacing().get() + 1))) * this.getScale()));
            g.pose().translate(0, Talk.lift());
        }
    }
}
