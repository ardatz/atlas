package atlas;

import atlas.stage.Place;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.WorldOptionsScreen;
import net.minecraft.client.gui.screens.achievement.StatsScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.social.SocialInteractionsScreen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** The camera leaves the player and circles; the menu is a hotbar of its own, with the same number keys. */
public final class Pause extends Room {
    private final List<Cell> cells = new ArrayList<>();
    private Cell last;
    private final Motion.Spring word = new Motion.Spring(1, 300, 24);

    public Pause() {
        super(Component.translatable("menu.game"), null);
    }

    @Override
    protected Place place() {
        return Place.HOME;
    }

    @Override
    protected void init() {
        cells.clear();
        List<Object[]> l = new ArrayList<>();
        l.add(new Object[]{Mats.GRASS_TOP, Mats.GRASS, I18n.get("menu.returnToGame"), (Runnable) this::onClose});
        l.add(new Object[]{Mats.GOLD, Mats.GOLD, I18n.get("gui.advancements"),
                (Runnable) () -> go(new AdvancementsScreen(minecraft.player.connection.getAdvancements(), this))});
        l.add(new Object[]{Mats.BOOKS, Mats.BOOKS, I18n.get("gui.stats"), (Runnable) () -> go(new StatsScreen(this, minecraft.player.getStats()))});
        l.add(new Object[]{Mats.PISTON_TOP, Mats.PISTON, I18n.get("menu.options").replace("...", ""),
                (Runnable) () -> go(new OptionsScreen(this, minecraft.options))});
        l.add(new Object[]{Mats.COMMAND, Mats.COMMAND, I18n.get("options.worldOptions.button").replace("...", ""),
                (Runnable) () -> go(new WorldOptionsScreen(this, minecraft.level))});
        l.add(new Object[]{Mats.BEE, Mats.BEE, I18n.get("gui.socialInteractions.title"), (Runnable) () -> go(new SocialInteractionsScreen(this))});
        if (FabricLoader.getInstance().isModLoaded("modmenu")) {
            l.add(new Object[]{Mats.CRAFT_TOP, Mats.CRAFT, AtlasLang.t("Modlar"), (Runnable) () -> {
                Screen s = Mods.menu(this);
                if (s != null) {
                    go(s);
                }
            }});
        }
        l.add(new Object[]{Mats.OBSERVER, Mats.OBSERVER, AtlasLang.t("Tüm seçenekler"), (Runnable) () -> Doors.original(new PauseScreen(true))});
        l.add(new Object[]{Mats.TNT_TOP, Mats.TNT, CommonComponents.disconnectButtonLabel(minecraft.isLocalServer()).getString(), (Runnable) this::leave});
        int n = l.size();
        int s = Math.min(52, (width - 40) / n - 5);
        int x = (width - n * (s + 5) + 5) / 2;
        int y = height - s - 26;
        for (int i = 0; i < n; i++) {
            Object[] o = l.get(i);
            Cell c = new Cell(i, x + i * (s + 5), y, s, (Mats) o[0], (Mats) o[1], (String) o[2], (Runnable) o[3]);
            cells.add(c);
            addRenderableWidget(c);
        }
        last = cells.getFirst();
    }

    private void go(Screen s) {
        minecraft.gui.setScreen(s);
    }

    private void leave() {
        Voyage.forget();
        minecraft.getReportingContext().draftReportHandled(minecraft, this,
                () -> minecraft.disconnectFromWorld(ClientLevel.DEFAULT_QUIT_MESSAGE), true);
    }

    @Override
    public void onClose() {
        Sfx.close();
        minecraft.gui.setScreen(null);
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        for (int i = 0; i < cells.size() && i < 9; i++) {
            if (minecraft.options.keyHotbarSlots[i].matches(e)) {
                cells.get(i).onPress(e);
                return true;
            }
        }
        return super.keyPressed(e);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        float in = Motion.outCubic(in(0, 0.4f));
        String where = minecraft.isLocalServer() && minecraft.getSingleplayerServer() != null
                ? minecraft.getSingleplayerServer().getWorldData().getLevelName()
                : minecraft.getCurrentServer() != null ? minecraft.getCurrentServer().name : "";
        long day = minecraft.level == null ? 0 : minecraft.level.getOverworldClockTime();
        Type.heavy(g, Type.fitHeavy(where, width * 0.6f, 2.6f), 24 - (1 - in) * 40, 24, 2.6f, Slab.alpha(Paints.TEXT, in));
        int minutes = (int) (Math.floorMod(day + 6000, 24000L) * 60 / 1000);
        Type.draw(g, AtlasLang.t("Gün") + " " + (day / 24000 + 1) + "   •   " + two(minutes / 60) + ":" + two(minutes % 60),
                25 - (1 - in) * 40, 50, 1.2f, Slab.alpha(Paints.SOFT, in));
        for (Cell c : cells) {
            if (c.isHoveredOrFocused() && c != last) {
                last = c;
                word.snap(0);
            }
        }
        float w = word.to(1);
        if (last != null) {
            Type.heavy(g, last.name, width * 0.5f, cells.getFirst().getY() - 30 + (1 - w) * 8, 1.8f, Slab.alpha(Paints.TEXT, Motion.clamp01(w) * in), 0.5f);
        }
        super.extractRenderState(g, mouseX, mouseY, a);
    }

    private static String two(int v) {
        return v < 10 ? "0" + v : String.valueOf(v);
    }

    private final class Cell extends AbstractButton {
        private final int n;
        private final Mats top;
        private final Mats side;
        final String name;
        private final Runnable action;
        private float turn = 0.62f;

        Cell(int n, int x, int y, int s, Mats top, Mats side, String name, Runnable action) {
            super(x, y, s, s, Component.literal(name));
            this.n = n;
            this.top = top;
            this.side = side;
            this.name = name;
            this.action = action;
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
            float in = in(n * 0.035f, 0.42f);
            float h = Paints.feel(this).hover.value;
            float press = Paints.feel(this).press.value;
            float y = getY() + (1 - Motion.outBack(in)) * 110 - h * 7;
            float cx = getX() + width * 0.5f;
            turn += Motion.spin() * h * 2.4f;
            Slab.draw(g, Mats.PANEL, getX(), y, width, height, 24 + h * 14, 0.66f + h * 0.2f, 1, 1);
            Mesh m = Mesh.ink();
            m.rect(getX() + 4, y + 4, getX() + width - 4, y + height - 4, 0x8C0A0C12);
            m.glow(cx, y + height * 0.5f, width * 0.72f, Slab.alpha(Paints.WARM, 0.5f * Motion.clamp01(h)));
            if (h > 0.02f) {
                m.rect(cx - width * 0.5f * h, y + height - 2, cx + width * 0.5f * h, y + height, Paints.WARM);
            }
            m.draw(g);
            Slab.cube(g, top, side, cx, y + height * 0.5f - h * 6 + press * 6, width * 0.42f * (1 + h * 0.26f), turn, 0.5f, 0.9f + h * 0.35f, 1);
            Type.heavy(g, String.valueOf(n + 1), getX() + 6, y + height - 13, 0.9f, Slab.alpha(Slab.mix(Paints.SOFT, Paints.WARM, Motion.clamp01(h)), 0.95f));
            handleCursor(g);
        }

        @Override
        public void onPress(InputWithModifiers input) {
            Debris.chips(side, getX() + width * 0.5f, getY() + height * 0.5f, 12);
            action.run();
        }

        @Override
        public void playDownSound(net.minecraft.client.sounds.SoundManager manager) {
            Sfx.press();
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
