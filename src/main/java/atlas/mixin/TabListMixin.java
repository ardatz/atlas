package atlas.mixin;

import atlas.Atlas;
import atlas.Side;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(PlayerTabOverlay.class)
public abstract class TabListMixin implements Side.Roster {
    @Shadow
    private Component header;
    @Shadow
    private Component footer;

    @Shadow
    private List<PlayerInfo> getPlayerInfos() {
        throw new AssertionError();
    }

    @Shadow
    public abstract Component getNameForDisplay(PlayerInfo info);

    @Override
    public void atlas$show(GuiGraphicsExtractor g, boolean down, Scoreboard sb, Objective o) {
        Side.roster(g, down, this.getPlayerInfos(), this::getNameForDisplay, this.header, this.footer, sb, o);
    }
}
