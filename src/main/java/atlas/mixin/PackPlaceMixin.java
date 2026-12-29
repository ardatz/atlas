package atlas.mixin;

import atlas.Atlas;
import atlas.Packs;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Your pack hangs right of the middle, so that there is room for you on the left. */
@Mixin(RecipeBookComponent.class)
public abstract class PackPlaceMixin {
    @Shadow
    public abstract boolean isVisible();

    @Inject(method = "updateScreenPosition", at = @At("RETURN"), cancellable = true)
    private void atlas$aside(int width, int imageWidth, CallbackInfoReturnable<Integer> cir) {
        if (!Atlas.off() && !this.isVisible() && Packs.ownBody() && Minecraft.getInstance().gui.screen() instanceof InventoryScreen) {
            cir.setReturnValue(Math.min((width - imageWidth) / 2 + 84, width - imageWidth - 34));
        }
    }
}
