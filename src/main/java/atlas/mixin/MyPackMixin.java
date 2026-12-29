package atlas.mixin;

import atlas.Atlas;
import atlas.Packs;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The small doll is not needed where the camera shows you yourself. */
@Mixin(InventoryScreen.class)
public class MyPackMixin {
    @Inject(method = "extractEntityInInventoryFollowsMouse", at = @At("HEAD"), cancellable = true)
    private static void atlas$noDoll(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int size, float offset, float mx, float my, LivingEntity who, CallbackInfo ci) {
        if (!Atlas.off() && Packs.ownBody() && Minecraft.getInstance().gui.screen() instanceof InventoryScreen) {
            ci.cancel();
        }
    }
}
