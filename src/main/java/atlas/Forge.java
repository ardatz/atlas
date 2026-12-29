package atlas;

import atlas.stage.Place;
import atlas.stage.Sets;
import atlas.stage.Stage;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.CreditsAndAttributionScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.ChatOptionsScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OnlineOptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.SkinCustomizationScreen;
import net.minecraft.client.gui.screens.options.SoundOptionsScreen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.client.gui.screens.options.controls.ControlsScreen;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import net.minecraft.client.gui.screens.telemetry.TelemetryInfoScreen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.function.Supplier;

/** The hall under the mountain: every group of settings is a block on a piston. */
public final class Forge extends Room {
    private final Options options;
    private int count;

    public Forge(Screen parent) {
        super(Component.translatable("options.title"), parent);
        this.options = net.minecraft.client.Minecraft.getInstance().options;
    }

    @Override
    protected Place place() {
        return Place.FORGE;
    }

    @Override
    protected void init() {
        count = 0;
        pad(Mats.OBSERVER, Mats.OBSERVER, "OBSERVER", "options.video", () -> new VideoSettingsScreen(this, minecraft, options));
        pad(Mats.JUKEBOX_TOP, Mats.JUKEBOX, "JUKEBOX", "options.sounds", () -> new SoundOptionsScreen(this, options));
        pad(Mats.CRAFT_TOP, Mats.CRAFT, "CRAFTING", "options.controls", () -> new ControlsScreen(this, options));
        pad(Mats.LODESTONE, Mats.LODESTONE, "LODESTONE", "Atlas", () -> new AtlasSettings(this));
        pad(Mats.LOOM, Mats.LOOM, "LOOM", "options.skinCustomisation", () -> new SkinCustomizationScreen(this, options));
        pad(Mats.BOOKS, Mats.BOOKS, "BOOKS", "options.chat", () -> new ChatOptionsScreen(this, options));
        pad(Mats.AMETHYST, Mats.AMETHYST, "AMETHYST", "options.resourcepack", this::packs);
        pad(Mats.CARTOGRAPHY_TOP, Mats.CARTOGRAPHY, "CARTOGRAPHY", "options.language",
                () -> new LanguageSelectScreen(this, options, minecraft.getLanguageManager()));
        pad(Mats.TARGET, Mats.TARGET, "TARGET", "options.accessibility", () -> new AccessibilityOptionsScreen(this, options));
        pad(Mats.SEA, Mats.SEA, "SEA", "options.online", () -> new OnlineOptionsScreen(this, options));

        AbstractWidget fov = options.fov().createButton(options);
        fov.setX(width / 2 - 206);
        fov.setY(height - 36);
        fov.setWidth(200);
        addRenderableWidget(fov);
        Choice done = new Choice(width / 2 + 6, height - 37, 200, 22, Choice.Look.PLATE, Mats.EMERALD, Mats.EMERALD,
                CommonComponents.GUI_DONE.getString(), "", this::onClose);
        done.textScale = 1.1f;
        addRenderableWidget(done);
        addRenderableWidget(new Choice(width - 34, 12, 22, 22, Choice.Look.CUBE, Mats.HAY, Mats.HAY,
                I18n.get("credits_and_attribution.screen.title"), "", () -> go(new CreditsAndAttributionScreen(this))));
        if (minecraft.allowsTelemetry()) {
            addRenderableWidget(new Choice(width - 62, 12, 22, 22, Choice.Look.CUBE, Mats.COMMAND, Mats.COMMAND,
                    I18n.get("options.telemetry").replace("...", ""), "", () -> go(new TelemetryInfoScreen(this, options))));
        }
    }

    private Screen packs() {
        return new PackSelectionScreen(minecraft.getResourcePackRepository(), repository -> {
            options.updateResourcePacks(repository);
            minecraft.gui.setScreen(this);
        }, minecraft.getResourcePackDirectory(), Component.translatable("resourcePack.title"));
    }

    private void pad(Mats top, Mats side, String vox, String key, Supplier<Screen> to) {
        String name = key.contains(".") ? I18n.get(key).replace("...", "") : key;
        addRenderableWidget(new Pad(count++, top, side, vox, name, () -> go(to.get())));
    }

    private void go(Screen next) {
        minecraft.gui.setScreen(next);
    }

    @Override
    public void removed() {
        options.save();
    }

    @Override
    protected void world(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        for (var w : children()) {
            if (w instanceof Pad p) {
                p.stand();
            }
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        float in = Motion.outCubic(in(0.05f, 0.45f));
        Mesh m = Mesh.ink();
        m.gradient(0, 0, width, 60, Slab.alpha(0xA005070C, in), 0x0005070C);
        m.gradient(0, height - 70, width, height, 0x0005070C, Slab.alpha(0xC005070C, in));
        m.draw(g);
        Type.heavy(g, title.getString(), 18 - (1 - in) * 30, 15, 2.0f, Slab.alpha(Paints.TEXT, in));
        super.extractRenderState(g, mouseX, mouseY, a);
    }

    /** One block on its piston. In a running game the pistons are drawn flat, without the hall. */
    private final class Pad extends AbstractButton {
        private final int n;
        private final Mats top;
        private final Mats side;
        private final String vox;
        private final String name;
        private final Runnable action;
        private final Motion.Spring rise = new Motion.Spring(0, 260, 17);
        private final float[] at = new float[3];
        private float turn;
        private boolean up;
        /** Where it is seen, between the whole pixels its clickable area is rounded to. */
        private float midX;
        private float seenY;
        private float unit;

        Pad(int n, Mats top, Mats side, String vox, String name, Runnable action) {
            super(0, 0, 84, 84, Component.literal(name));
            this.n = n;
            this.top = top;
            this.side = side;
            this.vox = vox;
            this.name = name;
            this.action = action;
            int col = n % 5;
            int row = n / 5;
            // the room's size, not that of this button
            int step = Math.min(112, (Forge.this.width - 40) / 5);
            setX(Forge.this.width / 2 + (col - 2) * step - 42);
            setY((int) (Forge.this.height * 0.46f) + (row == 0 ? -88 : 8));
        }

        /** Steps the piston and puts it into the hall; the clickable area follows what is seen. */
        void stand() {
            boolean over = isHoveredOrFocused();
            if (over != up) {
                up = over;
                Sfx.piston(over);
            }
            float r = rise.to(over ? 1 : 0);
            turn += Motion.spin() * (Math.max(0, r) * 1.6f);
            int col = n % 5;
            int row = n / 5;
            float x = 40 + (col - 2) * (row == 0 ? 6.4f : 5.2f);
            float z = row == 0 ? 27.5f : 36.5f;
            float base = row == 0 ? 8.0f : 5.0f;
            float in = Motion.outBack(in(0.15f + n * 0.05f, 0.5f));
            base -= (1 - in) * 9;
            for (float y = base - 1.6f; y > 3; y -= 1.6f) {
                Sets.block("DEEP_BRICK", x, y - 1.6f, z, 1.6f, 0, 0, 0);
            }
            Sets.block("PISTON", x, base - 1.6f, z, 1.6f, 0, 0, 0);
            float h = Math.max(0, r) * 1.5f;
            if (h > 0.05f) {
                Sets.block("PLANKS", x, base - 0.9f + h * 0.5f, z, 0.45f, 0, 0, 0);
                Sets.block("PLANKS", x, base - 1.0f + h, z, 0.45f, 0, 0, 0);
            }
            Sets.block(vox, x, base + 0.55f + h, z, 1.9f, turn + 0.6f, 0, 0.12f + Math.max(0, r) * 0.6f);
            if (Stage.project(x, base + h * 0.5f, z, at)) {
                float s = Stage.scaleAt(at[2]);
                int half = Math.max(16, (int) (s * 2.1f));
                setX((int) at[0] - half);
                setY((int) (at[1] - s * 1.9f));
                width = half * 2;
                height = (int) (s * 3.8f) + 12;
                midX = at[0];
                seenY = at[1] - s * 1.9f;
                unit = s;
            }
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
            float in = in(0.25f + n * 0.05f, 0.3f);
            boolean hall = minecraft.level == null;
            float cx = hall ? midX : getX() + width * 0.5f;
            float r = rise.value;
            float y = getY() + height - 12;
            if (minecraft.level != null) {
                r = rise.to(isHoveredOrFocused() ? 1 : 0);
                turn += Motion.spin() * (r * 1.8f);
                float pop = Motion.outBack(in);
                float c = getY() + 36;
                Slab.draw(g, Mats.PANEL, cx - 26, c + 14, 52, 14, 20, 0.6f, in, 1);
                Mesh m = Mesh.ink();
                m.glow(cx, c - r * 8, 44, Slab.alpha(Paints.WARM, 0.35f * Math.max(0, r)));
                m.draw(g);
                if (r > 0.05f) {
                    Slab.cube(g, Mats.OAK, Mats.OAK, cx, c + 12 - r * 5, 9, 0.785f, 0.5f, 0.8f, 1);
                }
                Slab.cube(g, top, side, cx, c - r * 9, 27 * pop, 0.62f + turn, 0.5f, 0.85f + r * 0.35f, 1);
            }
            int color = Slab.mix(Paints.TEXT, 0xFFFFE2A8, Motion.clamp01(r));
            // the name is a plate fixed to the front of the piston, never wider than its own column
            float most = Math.min(112, (Pad.this.n < 5 ? 0.92f : 1.0f) * (hall ? unit * (n < 5 ? 6.0f : 4.9f) : (Forge.this.width - 40) / 5f - 4)) - 10;
            float s = Math.min(1.0f, most / Math.max(1, Type.heavyWidth(name, 1))) * (1 + Math.max(0, r) * 0.06f);
            float w = Type.heavyWidth(name, s) + 10;
            float ty = hall ? seenY + unit * 2.55f : y - 3;
            ty += (1 - in) * 8;
            Slab.draw(g, r > 0.5f ? Mats.COPPER : Mats.PANEL, cx - w * 0.5f, ty, w, 13, 7, 0.55f + Math.max(0, r) * 0.3f, in, 1);
            Type.heavy(g, name, cx, ty + 6.5f - 3.6f * s, s, Slab.alpha(color, in), 0.5f);
            handleCursor(g);
        }

        @Override
        public void onPress(InputWithModifiers input) {
            Debris.chips(side, getX() + width * 0.5f, getY() + height * 0.4f, 12);
            Stage.shove(0, 0, -7);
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
