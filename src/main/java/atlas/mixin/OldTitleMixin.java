package atlas.mixin;

import atlas.Atlas;
import atlas.Paints;
import atlas.Type;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Screens that write their own name at the top get the same heavy letters as the rest. */
@Mixin(GuiGraphicsExtractor.class)
public class OldTitleMixin {
    @Inject(method = "centeredText(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V", at = @At("HEAD"), cancellable = true)
    private void atlas$title(Font font, Component text, int x, int y, int color, CallbackInfo ci) {
        Screen s = Minecraft.getInstance().gui.screen();
        if (s == null || y > 24 || Atlas.off() || text != s.getTitle()) {
            return;
        }
        String t = text.getString();
        float scale = Math.min(1.7f, (s.width - 20) / Math.max(1, Type.heavyWidth(t, 1)));
        Type.heavy((GuiGraphicsExtractor) (Object) this, t, x, y + 4.5f - 3.7f * scale, scale, Paints.TEXT, 0.5f);
        ci.cancel();
    }
}
