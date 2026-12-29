package atlas.mixin;

import atlas.Feel;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(AbstractWidget.class)
public class AbstractWidgetMixin implements Feel.Has {
    @Unique
    private Feel atlas$feel;

    @Override
    public Feel atlas$feel() {
        if (this.atlas$feel == null) {
            this.atlas$feel = new Feel();
        }
        return this.atlas$feel;
    }
}
