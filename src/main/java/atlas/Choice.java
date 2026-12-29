package atlas;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;

/** One line of a main menu: a turning block and a heavy word that a stone plate slides out under. */
public class Choice extends AbstractButton {
    /** How a choice is drawn. */
    public enum Look {
        /** A tall line with a caption. */
        LINE,
        /** Only a block; its name appears beside the pointer. */
        CUBE,
        /** A plain plate with a word. */
        PLATE
    }

    private final Mats top;
    private final Mats side;
    private final Look look;
    private final String word;
    private final String caption;
    private final Runnable action;
    private float turn;
    public float order;
    public float textScale = 1.5f;

    public Choice(int x, int y, int w, int h, Look look, Mats top, Mats side, String word, String caption, Runnable action) {
        super(x, y, w, h, Component.literal(word));
        this.look = look;
        this.top = top;
        this.side = side;
        this.word = word;
        this.caption = caption;
        this.action = action;
        this.turn = 0.62f;
    }

    @Override
    public void onPress(InputWithModifiers input) {
        Paints.feel(this).pressed();
        Debris.chips(side, getX() + Math.min(width * 0.5f, 18), getY() + height * 0.5f, 9);
        action.run();
    }

    @Override
    public void playDownSound(net.minecraft.client.sounds.SoundManager manager) {
        Sfx.press();
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        Feel f = Paints.feel(this);
        float hover = f.hover.value;
        float in = f.content();
        float x = getX();
        float y = getY();
        turn += Motion.dt() * hover * 2.6f;
        float rest = 0.62f + (float) Math.sin(Motion.time() * 0.6f + y * 0.05f) * 0.14f * Motion.idle();
        if (look == Look.LINE) {
            float cube = Math.min(16, height * 0.5f) * (1 + hover * 0.22f);
            float cx = x + 17;
            float cy = y + height * 0.5f;
            float slide = Motion.clamp01(hover);
            if (slide > 0.01f) {
                Slab.draw(g, Mats.PANEL, x, y + 1, width * (0.3f + 0.7f * Motion.outCubic(slide)), height - 2, 18 * slide, 0.8f,
                        1, slide);
            }
            Mesh glow = Mesh.ink();
            glow.glow(cx, cy, 24, Slab.alpha(Paints.WARM, 0.34f * slide * in));
            glow.draw(g);
            float drop = (1 - in) * -18;
            Slab.cube(g, top, side, cx, cy + drop - (float) Math.sin(Motion.time() * 5) * 0.8f * slide, cube, rest + turn, 0.5f,
                    0.85f + slide * 0.35f, in);
            float shift = 38 + slide * 7 - (1 - in) * 16;
            float ty = y + height * 0.5f - 3.6f * textScale - slide * 3.0f * (caption.isEmpty() ? 0 : 1);
            Type.heavy(g, word, x + shift, ty, textScale, Slab.alpha(Slab.mix(Paints.TEXT, 0xFFFFE2A8, slide), in));
            if (!caption.isEmpty() && slide > 0.02f) {
                Type.draw(g, Type.fit(caption, width - shift - 8, 0.8f), x + shift, y + height * 0.5f + 5.5f, 0.8f, Slab.alpha(Paints.SOFT, slide));
            }
        } else if (look == Look.CUBE) {
            float cx = x + width * 0.5f;
            float cy = y + height * 0.5f;
            Mesh glow = Mesh.ink();
            glow.glow(cx, cy, width, Slab.alpha(Paints.WARM, 0.4f * Motion.clamp01(hover) * in));
            glow.draw(g);
            Slab.cube(g, top, side, cx, cy + (1 - in) * -20 - hover * 2, width * 0.56f * (1 + hover * 0.25f), rest + turn, 0.5f,
                    0.8f + hover * 0.4f, in);
            if (hover > 0.05f) {
                float w = Type.width(word, 0.9f);
                float tx = Math.min(cx - w * 0.5f, g.guiWidth() / g.pose().m00() - w - 4);
                Type.draw(g, word, Math.max(3, tx), y - 9 - hover * 2, 0.9f, Slab.alpha(Paints.TEXT, hover));
            }
        } else {
            Paints.button(g, f, x, y, width, height, active, 1.0f);
            float cube = height * 0.42f;
            float lead = top == null ? 0 : cube + 8;
            float scale = Math.clamp((width - lead - 10) / Math.max(1, Type.heavyWidth(word, 1)), textScale * 0.68f, textScale);
            String s = Type.fitHeavy(word, width - lead - 8, scale);
            float w = Type.heavyWidth(s, scale) + lead;
            float tx = x + (width - w) * 0.5f;
            if (top != null) {
                Slab.cube(g, top, side, tx + cube * 0.6f, y + height * 0.5f, cube, rest + turn, 0.5f, active ? 0.9f + hover * 0.4f : 0.4f, in);
            }
            Type.heavy(g, s, tx + lead, y + height * 0.5f - 3.7f * scale, scale,
                    Slab.alpha(active ? Slab.mix(Paints.TEXT, 0xFFFFE2A8, Motion.clamp01(hover)) : 0xFF80838E, in));
        }
        handleCursor(g);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
