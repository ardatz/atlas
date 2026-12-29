package atlas;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;

/** Sits at the right end of your pack's upper rim and puts the pack in order. */
public final class SortButton extends AbstractButton {
    public static final int SIZE = 12;

    private final AbstractContainerScreen<?> screen;

    public SortButton(AbstractContainerScreen<?> screen) {
        super(0, 0, SIZE, SIZE, Component.literal(AtlasLang.t("Sırala")));
        this.screen = screen;
        setTooltip(Tooltip.create(getMessage()));
    }

    @Override
    public void onPress(InputWithModifiers input) {
        AtlasChest.sort(screen);
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        Feel f = Paints.feel(this);
        Paints.button(g, f, getX(), getY(), width, height, active, 1);
        float hover = Motion.clamp01(f.hover.value);
        Mesh m = Mesh.ink();
        for (int i = 0; i < 3; i++) { // three lines, longest first; they fall in line under the pointer
            float y = getY() + 3 + i * 2.33f;
            float x = getX() + 3;
            float w = 6 - i * 2;
            m.rect(x + 0.33f, y + 0.33f, x + w + 0.33f, y + 1.67f, Slab.alpha(0xFF000000, 0.6f * f.content()));
            m.rect(x, y, x + w, y + 1.33f, Slab.alpha(Slab.mix(Paints.TEXT, Paints.WARM, hover), f.content()));
        }
        m.draw(g);
        handleCursor(g);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
