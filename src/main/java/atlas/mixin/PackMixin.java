package atlas.mixin;

import atlas.Atlas;
import atlas.AtlasChest;
import atlas.AtlasLang;
import atlas.Packs;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class PackMixin implements Packs.Has {
    @Shadow
    protected int leftPos;
    @Shadow
    protected int topPos;
    @Shadow
    @Final
    protected int imageWidth;
    @Shadow
    @Final
    protected int imageHeight;
    @Shadow
    protected int titleLabelX;
    @Shadow
    protected int titleLabelY;
    @Shadow
    protected int inventoryLabelX;
    @Shadow
    protected int inventoryLabelY;
    @Shadow
    protected Slot hoveredSlot;
    @Unique
    private Packs.State atlas$state;
    @Unique
    private EditBox atlas$search;

    @Shadow
    private Slot getHoveredSlot(double x, double y) {
        throw new AssertionError();
    }

    @Override
    public Packs.State atlas$pack() {
        if (this.atlas$state == null) {
            this.atlas$state = new Packs.State();
        }
        return this.atlas$state;
    }

    @Override
    public int atlas$left() {
        return this.leftPos;
    }

    @Override
    public int atlas$top() {
        return this.topPos;
    }

    @Override
    public int atlas$wide() {
        return this.imageWidth;
    }

    @Override
    public int atlas$tall() {
        return this.imageHeight;
    }

    @Override
    public Slot atlas$over() {
        return this.hoveredSlot;
    }

    @Override
    public void atlas$labels(int titleX, int titleY, int packX, int packY) {
        this.titleLabelX = titleX == Integer.MIN_VALUE ? Math.max(this.titleLabelX, 18) : titleX;
        this.titleLabelY = titleY;
        this.inventoryLabelY = packY;
    }

    @Unique
    private atlas.SortButton atlas$sort;

    /** The pack moves aside for the recipe book, and its button with it. */
    @Unique
    private void atlas$follow() {
        if (this.atlas$sort == null) {
            return;
        }
        for (Slot s : ((AbstractContainerScreen<?>) (Object) this).getMenu().slots) {
            if (s.container instanceof net.minecraft.world.entity.player.Inventory && s.getContainerSlot() == 17) { // the last of the upper row
                this.atlas$sort.setPosition(this.leftPos + s.x + 17 - atlas.SortButton.SIZE, this.topPos + s.y - 1 - atlas.SortButton.SIZE);
                return;
            }
        }
    }

    @Inject(method = "init()V", at = @At("TAIL"))
    private void atlas$arrange(CallbackInfo ci) {
        AbstractContainerScreen<?> self = (AbstractContainerScreen<?>) (Object) this;
        Packs.arrange(self);
        String typed = this.atlas$search == null ? "" : this.atlas$search.getValue();
        this.atlas$search = null;
        if (Atlas.off()) {
            return;
        }
        if (!(self instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen)) {
            this.topPos = Math.max(8, this.topPos - 7);
        }
        this.atlas$sort = null;
        if (self instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen) {
            this.atlas$sort = ((ScreenAccessor) self).atlas$add(new atlas.SortButton(self));
            atlas$follow();
        }
        if (!AtlasChest.isStorage(self)) {
            return;
        }
        // tools stand beside the block, not on top of it
        ScreenAccessor screen = (ScreenAccessor) self;
        int x = this.leftPos + this.imageWidth + 12;
        int w = Math.min(84, self.width - x - 4);
        if (w < 40) {
            x = this.leftPos + this.imageWidth - 84;
            w = 84;
        }
        if (this.leftPos - w - 6 >= 2 && net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("jei")) {
            x = this.leftPos - w - 6; // JEI fills the right side with its items
        }
        EditBox search = new EditBox(Minecraft.getInstance().font, x, this.topPos + 2, w, 18, Component.literal(AtlasLang.t("Ara")));
        search.setHint(Component.literal(AtlasLang.t("Ara...")));
        search.setValue(typed);
        this.atlas$search = screen.atlas$add(search);
        screen.atlas$add(Button.builder(Component.literal(AtlasLang.t("Sırala")), b -> AtlasChest.sort(self)).bounds(x, this.topPos + 25, w, 18).build());
        screen.atlas$add(Button.builder(Component.literal(AtlasLang.t("Boşalt")), b -> AtlasChest.deposit(self)).bounds(x, this.topPos + 47, w, 18).build());
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void atlas$keys(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (Atlas.off()) {
            return;
        }
        // while typing, the inventory key is a letter and not "close"
        if (this.atlas$search != null && this.atlas$search.isFocused() && !event.isEscape()) {
            this.atlas$search.keyPressed(event);
            cir.setReturnValue(true);
            return;
        }
        if (AtlasChest.SORT.matches(event) && AtlasChest.sort((AbstractContainerScreen<?>) (Object) this)) {
            cir.setReturnValue(true);
        }
    }

    /** Slots reach past the sheet the game thinks it drew; pressing one is never "outside". */
    @WrapOperation(method = {"mouseClicked", "mouseReleased"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;hasClickedOutside(DDII)Z"))
    private boolean atlas$inside(AbstractContainerScreen<?> self, double x, double y, int left, int top, Operation<Boolean> original) {
        if (!Atlas.off()) {
            boolean creative = self instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
            if (this.getHoveredSlot(x, y) != null || !creative && x >= left - 40 && x < left + this.imageWidth + 6 && y >= top - 6 && y < top + this.imageHeight + 16) {
                return false;
            }
        }
        return original.call(self, x, y, left, top);
    }

    @Inject(method = "extractSlots", at = @At("HEAD"))
    private void atlas$watch(GuiGraphicsExtractor g, int mouseX, int mouseY, CallbackInfo ci) {
        if (!Atlas.off()) {
            atlas$follow();
            Packs.watch((AbstractContainerScreen<?>) (Object) this);
        }
    }

    @Inject(method = "extractSlots", at = @At("TAIL"))
    private void atlas$over(GuiGraphicsExtractor g, int mouseX, int mouseY, CallbackInfo ci) {
        if (!Atlas.off()) {
            g.nextStratum();
            Packs.flying(g, (AbstractContainerScreen<?>) (Object) this);
            Packs.lid(g, (AbstractContainerScreen<?>) (Object) this);
        }
    }

    @WrapOperation(method = "extractSlots", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;extractSlot(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/world/inventory/Slot;II)V"))
    private void atlas$slot(AbstractContainerScreen<?> self, GuiGraphicsExtractor g, Slot slot, int mouseX, int mouseY, Operation<Void> original) {
        Packs.pose(g, self, slot);
        original.call(self, g, slot, mouseX, mouseY);
        g.pose().popMatrix();
        if (!Atlas.off()) {
            AtlasChest.dim(g, this.atlas$search, slot);
        }
    }

    @Inject(method = "extractCarriedItem", at = @At("HEAD"))
    private void atlas$carry(GuiGraphicsExtractor g, int mouseX, int mouseY, CallbackInfo ci) {
        g.pose().pushMatrix();
        if (!Atlas.off()) {
            g.nextStratum();
            Packs.carried(g, (AbstractContainerScreen<?>) (Object) this, mouseX, mouseY);
        }
    }

    @Inject(method = "extractCarriedItem", at = @At("RETURN"))
    private void atlas$carried(GuiGraphicsExtractor g, int mouseX, int mouseY, CallbackInfo ci) {
        g.pose().popMatrix();
    }
}
