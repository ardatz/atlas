package atlas.mixin;

import atlas.Atlas;
import atlas.Side;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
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

@Mixin(Hud.class)
public abstract class HudTabMixin {
    @Shadow
    @Final
    private Minecraft minecraft;
    @Shadow
    @Final
    private PlayerTabOverlay tabList;

    @Inject(method = "extractTabList", at = @At("HEAD"), cancellable = true)
    private void atlas$roster(GuiGraphicsExtractor g, DeltaTracker delta, CallbackInfo ci) {
        if (Atlas.off() || !Atlas.Set.TABLIST.on() || this.minecraft.level == null || this.minecraft.player == null) {
            return;
        }
        Scoreboard sb = this.minecraft.level.getScoreboard();
        Objective o = sb.getDisplayObjective(DisplaySlot.LIST);
        boolean down = this.minecraft.options.keyPlayerList.isDown()
                && (!this.minecraft.isLocalServer() || this.minecraft.player.connection.getListedOnlinePlayers().size() > 1 || o != null);
        this.tabList.setVisible(down);
        g.nextStratum();
        ((Side.Roster) this.tabList).atlas$show(g, down, sb, o);
        ci.cancel();
    }
}

