package atlas;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

import java.util.LinkedHashMap;
import java.util.Map;

/** Text in Atlas's two typefaces, at any size and at fractions of a pixel. */
public final class Type {
    private static final Style HEAVY = Style.EMPTY.withFont(
            new FontDescription.Resource(Identifier.fromNamespaceAndPath("atlas", "heavy")));

    private record Shaped(FormattedCharSequence text, int width) {
    }

    private static final Map<String, Shaped> HEAVY_CACHE = cache();
    private static final Map<String, Shaped> BODY_CACHE = cache();

    private Type() {
    }

    private static Map<String, Shaped> cache() {
        return new LinkedHashMap<>(256, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, Shaped> eldest) {
                return size() > 400;
            }
        };
    }

    /** Fonts were loaded again. */
    public static void forget() {
        HEAVY_CACHE.clear();
        BODY_CACHE.clear();
    }

    private static Shaped shape(String s, boolean heavy) {
        Map<String, Shaped> cache = heavy ? HEAVY_CACHE : BODY_CACHE;
        Shaped r = cache.get(s);
        if (r == null) {
            FormattedCharSequence t = Component.literal(s).withStyle(heavy ? HEAVY : Style.EMPTY).getVisualOrderText();
            r = new Shaped(t, Minecraft.getInstance().font.width(t));
            cache.put(s, r);
        }
        return r;
    }

    public static float width(String s, float scale) {
        return shape(s, false).width * scale;
    }

    public static float heavyWidth(String s, float scale) {
        return shape(s, true).width * scale;
    }

    public static void draw(GuiGraphicsExtractor g, String s, float x, float y, float scale, int argb) {
        put(g, shape(s, false), x, y, scale, argb);
    }

    public static void heavy(GuiGraphicsExtractor g, String s, float x, float y, float scale, int argb) {
        put(g, shape(s, true), x, y, scale, argb);
    }

    /** @param at 0 left, 0.5 centred, 1 right */
    public static void draw(GuiGraphicsExtractor g, String s, float x, float y, float scale, int argb, float at) {
        Shaped t = shape(s, false);
        put(g, t, x - t.width * scale * at, y, scale, argb);
    }

    public static void heavy(GuiGraphicsExtractor g, String s, float x, float y, float scale, int argb, float at) {
        Shaped t = shape(s, true);
        put(g, t, x - t.width * scale * at, y, scale, argb);
    }

    /** Shortened with an ellipsis to fit a width. */
    public static String fit(String s, float width, float scale) {
        if (width(s, scale) <= width) {
            return s;
        }
        Font font = Minecraft.getInstance().font;
        return font.plainSubstrByWidth(s, (int) (width / scale) - 6) + "…";
    }

    public static String fitHeavy(String s, float width, float scale) {
        String r = s;
        while (r.length() > 1 && heavyWidth(r.length() == s.length() ? r : r + "…", scale) > width) {
            r = r.substring(0, r.length() - 1);
        }
        return r.length() == s.length() ? s : r + "…";
    }

    private static void put(GuiGraphicsExtractor g, Shaped t, float x, float y, float scale, int argb) {
        if (argb >>> 24 < 5) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        // one shadow, straight down, like a thing with thickness
        int shadow = (int) ((argb >>> 24) * 0.62f) << 24 | 0x07080C;
        g.pose().translate(0, 1.0f / Math.max(1.0f, scale * 0.8f));
        g.text(font, t.text, 0, 0, shadow, false);
        g.pose().translate(0, -1.0f / Math.max(1.0f, scale * 0.8f));
        g.text(font, t.text, 0, 0, argb, false);
        g.pose().popMatrix();
    }
}
