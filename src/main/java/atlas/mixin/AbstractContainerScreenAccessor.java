package atlas.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
    @Mutable
    @Accessor("imageWidth")
    void atlas$setImageWidth(int width);

    @Mutable
    @Accessor("imageHeight")
    void atlas$setImageHeight(int height);

    @Accessor("imageWidth")
    int atlas$getImageWidth();

    @Accessor("imageHeight")
    int atlas$getImageHeight();

    @Accessor("leftPos")
    int atlas$getLeftPos();

    @Accessor("topPos")
    int atlas$getTopPos();

    @Accessor("leftPos")
    void atlas$setLeftPos(int leftPos);

    @Accessor("topPos")
    void atlas$setTopPos(int topPos);
}
