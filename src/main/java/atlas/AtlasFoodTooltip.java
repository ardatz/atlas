package atlas;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.inventory.tooltip.TooltipComponent;

/** A food's tooltip picture: the hunger it restores as drumsticks, its saturation as golden ones below. */
public record AtlasFoodTooltip(int nutrition, float saturation) implements TooltipComponent, ClientTooltipComponent {

    private int hungerUnits() {
        return Math.max(0, this.nutrition);
    }

    private int saturationUnits() {
        return (int) Math.ceil(this.saturation - 0.05f);
    }

    @Override
    public int getHeight(Font font) {
        return this.saturationUnits() > 0 ? 22 : 12;
    }

    @Override
    public int getWidth(Font font) {
        return (Math.max(this.hungerUnits(), this.saturationUnits()) + 1) / 2 * 9 + 1;
    }

    @Override
    public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor g) {
        row(g, x, y, this.hungerUnits(), Mats.HAY);
        row(g, x, y + 11, this.saturationUnits(), Mats.GOLD);
    }

    /** One bale for two units, a flat one for a single unit. */
    private static void row(GuiGraphicsExtractor g, int x, int y, int units, Mats mat) {
        for (int i = 0; i < (units + 1) / 2; i++) {
            boolean whole = units - i * 2 >= 2;
            float turn = 0.6f + (float) Math.sin(Motion.time() * 2.0f + i * 0.5f) * 0.25f * Motion.idle();
            Slab.cube(g, mat, mat, x + i * 9 + 4.5f, y + 5, whole ? 6.2f : 4.2f, turn, 0.5f, 1.05f, 1.0f);
        }
    }
}
