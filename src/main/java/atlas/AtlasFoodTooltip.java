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
        return this.saturationUnits() > 0 ? 25 : 13;
    }

    @Override
    public int getWidth(Font font) {
        return (Math.max(this.hungerUnits(), this.saturationUnits()) + 1) / 2 * 11 + 1;
    }

    @Override
    public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor g) {
        row(g, x, y, this.hungerUnits(), false);
        row(g, x, y + 12, this.saturationUnits(), true);
    }

    /** One drumstick for two units, half of one for a single unit; saturation is only the outline of one, in gold. */
    private static void row(GuiGraphicsExtractor g, int x, int y, int units, boolean hollow) {
        Mesh m = Mesh.ink();
        for (int i = 0; i < (units + 1) / 2; i++) {
            float fill = units - i * 2 >= 2 ? 1 : 0.5f;
            float cx = x + i * 11 + 5.5f;
            float cy = y + 5.5f + (float) Math.sin(Motion.wave() * 2.4f - i * 0.6f) * 0.5f * Motion.idle();
            if (hollow) {
                Icons.hollow(m, cx, cy, 11, fill, 0xFFFFC93C);
            } else {
                Icons.haunch(m, cx, cy, 11, 0, fill, 0xFFC8763A);
            }
        }
        m.draw(g);
    }
}
