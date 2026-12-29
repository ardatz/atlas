package atlas;

import atlas.stage.Place;
import atlas.stage.Sets;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.CreditsAndAttributionScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** The ledge above the lake, with the name built on the other shore. */
public final class Title extends Room {
    public Title() {
        super(Component.translatable("narrator.screen.title"), null);
    }

    @Override
    protected Place place() {
        return Place.HOME;
    }

    @Override
    protected void init() {
        int x = 26;
        int h = 33;
        List<Object[]> lines = new ArrayList<>();
        lines.add(new Object[]{Mats.GRASS_TOP, Mats.GRASS, I18n.get("menu.singleplayer"), AtlasLang.t("Dünyaların gökyüzünde seni bekliyor"),
                (Runnable) () -> go(new SelectWorldScreen(this))});
        lines.add(new Object[]{Mats.HEADS, Mats.HEADS, I18n.get("menu.multiplayer"), AtlasLang.t("Bir geçitten içeri adım at"),
                (Runnable) () -> go(new JoinMultiplayerScreen(this))});
        lines.add(new Object[]{Mats.PISTON_TOP, Mats.PISTON, I18n.get("menu.options").replace("...", ""), AtlasLang.t("Dağın altındaki ocak"),
                (Runnable) () -> go(new OptionsScreen(this, minecraft.options))});
        if (FabricLoader.getInstance().isModLoaded("modmenu")) {
            lines.add(new Object[]{Mats.CRAFT_TOP, Mats.CRAFT, AtlasLang.t("Modlar"), AtlasLang.t("Kurulu her şey"),
                    (Runnable) this::mods});
        }
        lines.add(new Object[]{Mats.TNT_TOP, Mats.TNT, I18n.get("menu.quit"), AtlasLang.t("Dünya seni bekler"), (Runnable) minecraft::stop});
        int y = (int) (height * 0.5f - lines.size() * h * 0.5f + 8);
        for (Object[] l : lines) {
            Choice c = new Choice(x, y, 216, h - 2, Choice.Look.LINE, (Mats) l[0], (Mats) l[1], (String) l[2], (String) l[3], (Runnable) l[4]);
            c.textScale = 1.7f;
            addRenderableWidget(c);
            y += h;
        }
        int s = 24;
        int cx = width - 14 - s;
        int cy = height - 12 - s;
        cx = cube(cx, cy, s, Mats.GOLD, Mats.GOLD, "Realms", () -> go(new com.mojang.realmsclient.RealmsMainScreen(this)));
        cx = cube(cx, cy, s, Mats.BOOKS, Mats.BOOKS, I18n.get("credits_and_attribution.screen.title"), () -> go(new CreditsAndAttributionScreen(this)));
        cx = cube(cx, cy, s, Mats.TARGET, Mats.TARGET, I18n.get("options.accessibility").replace("...", ""),
                () -> go(new AccessibilityOptionsScreen(this, minecraft.options)));
        cx = cube(cx, cy, s, Mats.CARTOGRAPHY_TOP, Mats.CARTOGRAPHY, I18n.get("options.language").replace("...", ""),
                () -> go(new LanguageSelectScreen(this, minecraft.options, minecraft.getLanguageManager())));
        cube(cx, cy, s, Mats.LODESTONE, Mats.LODESTONE, "Atlas", () -> go(new AtlasSettings(this)));
    }

    private int cube(int x, int y, int s, Mats top, Mats side, String name, Runnable action) {
        addRenderableWidget(new Choice(x, y, s, s, Choice.Look.CUBE, top, side, name, "", action));
        return x - s - 6;
    }

    private void go(Screen next) {
        Sfx.fly();
        minecraft.gui.setScreen(next);
    }

    private void mods() {
        Screen s = Mods.menu(this);
        if (s != null) {
            go(s);
        }
    }

    @Override
    protected void world(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        Sets.name(mouseX, mouseY);
        Sets.player(mouseX, mouseY);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        // a dark breath under the words, so that they read in any light
        Mesh m = Mesh.ink();
        float in = in(0.1f, 0.6f);
        m.across(0, 0, 250, height, (int) (150 * in) << 24 | 0x05070C, 0x05070C);
        m.draw(g);
        super.extractRenderState(g, mouseX, mouseY, a);
        String version = "Minecraft " + SharedConstants.getCurrentVersion().name() + "   Atlas " + Mods.version();
        Type.draw(g, version, 10, height - 13, 0.8f, Slab.alpha(Paints.SOFT, 0.8f * in));
        Type.draw(g, "© Mojang AB", 10, height - 22, 0.7f, Slab.alpha(Paints.SOFT, 0.5f * in));
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        return super.keyPressed(event);
    }
}
