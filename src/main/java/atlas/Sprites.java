package atlas;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;

/**
 * Every picture the game's own screens are put together from is looked up here by name and drawn as something solid
 * instead, so that a screen Atlas has never seen, from the game or from another mod, still belongs to it.
 */
public final class Sprites {
    enum Kind {
        LEAVE, NOTHING, PLATE, TAB, CHECK, KNOB, KNOB_OFF, GROOVE, FIELD, WELL, PANEL, NEXT, BACK, UP, DOWN, CROSS, TICK, LOCK, UNLOCK,
        TOAST, TIP, TIP_FRAME, RIM_TASK, RIM_GOAL, RIM_CHALLENGE, BAR, BAR_OFF, FLAME, ARROW, BUBBLES, FUEL, BREW, WRONG, BEAM, BOOK
    }

    private record Look(Kind kind, boolean hot, boolean on, boolean off) {
    }

    private static final Map<Identifier, Look> LOOKS = new HashMap<>();
    private static final Map<Long, float[]> GLOW = new HashMap<>();
    private static boolean busy;
    /** Set while a toast is being drawn: its words were made for light paper. */
    public static boolean toast;

    private Sprites() {
    }

    private static Look look(Identifier id) {
        Look l = LOOKS.get(id);
        if (l == null) {
            String p = id.getPath();
            l = new Look(kind(p, id.getNamespace()), p.endsWith("_highlighted"), p.contains("selected") && !p.contains("unselected") || p.contains("filter_enabled")
                    || p.contains("_obtained"), p.contains("disabled") || p.endsWith("uncraftable"));
            LOOKS.put(id, l);
        }
        return l;
    }

    private static Kind kind(String p, String space) {
        if (p.startsWith("tooltip/")) {
            return p.endsWith("frame") ? Kind.TIP_FRAME : p.endsWith("background") ? Kind.TIP : Kind.LEAVE;
        }
        if (!space.equals("minecraft")) {
            return Kind.LEAVE;
        }
        String n = p.substring(p.lastIndexOf('/') + 1).replace("_highlighted", "").replace("_disabled", "");
        if (p.startsWith("toast/")) {
            return switch (n) {
                case "advancement", "recipe", "system", "tutorial", "now_playing" -> Kind.TOAST;
                default -> Kind.LEAVE;
            };
        }
        if (p.startsWith("widget/")) {
            return switch (n) {
                case "button", "realms_button" -> Kind.PLATE;
                case "tab", "tab_selected" -> Kind.TAB;
                case "checkbox", "checkbox_selected" -> Kind.CHECK;
                case "scroller" -> Kind.KNOB;
                case "scroller_background" -> Kind.GROOVE;
                case "text_field" -> Kind.FIELD;
                case "slot_frame" -> Kind.WELL;
                case "cross_button" -> Kind.CROSS;
                case "page_forward" -> Kind.NEXT;
                case "page_backward" -> Kind.BACK;
                case "locked_button" -> Kind.LOCK;
                case "unlocked_button" -> Kind.UNLOCK;
                default -> Kind.LEAVE;
            };
        }
        if (p.startsWith("server_list/") || p.startsWith("transferable_list/") || p.startsWith("world_list/")) {
            return switch (n) {
                case "join", "select", "marked_join" -> Kind.NEXT;
                case "unselect" -> Kind.BACK;
                case "move_up" -> Kind.UP;
                case "move_down" -> Kind.DOWN;
                default -> Kind.LEAVE;
            };
        }
        if (p.startsWith("advancements/")) {
            return n.startsWith("tab_") ? Kind.TAB : n.startsWith("task_") ? Kind.RIM_TASK : n.startsWith("goal_") ? Kind.RIM_GOAL
                    : n.startsWith("challenge_") ? Kind.RIM_CHALLENGE : n.equals("box_unobtained") ? Kind.BAR_OFF : Kind.BAR;
        }
        if (p.startsWith("recipe_book/")) {
            return switch (n) {
                case "tab", "tab_selected" -> Kind.TAB;
                case "page_forward" -> Kind.NEXT;
                case "page_backward" -> Kind.BACK;
                case "overlay_recipe" -> Kind.PANEL;
                case "button" -> Kind.BOOK;
                default -> n.startsWith("slot_") || n.endsWith("_overlay") ? Kind.WELL : n.contains("filter") ? Kind.CHECK : Kind.LEAVE;
            };
        }
        if (p.startsWith("container/")) {
            if (n.startsWith("tab_")) {
                return Kind.TAB;
            }
            return switch (n) {
                case "scroller" -> p.endsWith("disabled") ? Kind.KNOB_OFF : Kind.KNOB;
                case "slot", "chest_slots", "slot_background" -> Kind.NOTHING;
                case "slot_highlight_back", "slot_highlight_front" -> p.startsWith("container/bundle") ? Kind.LEAVE : Kind.NOTHING;
                case "text_field" -> Kind.FIELD;
                case "button", "button_selected", "recipe", "recipe_selected", "pattern", "pattern_selected", "enchantment_slot" -> Kind.PLATE;
                case "confirm" -> Kind.TICK;
                case "cancel" -> Kind.CROSS;
                case "error", "out_of_stock", "trade_arrow_out_of_stock" -> Kind.WRONG;
                case "trade_arrow" -> Kind.NEXT;
                case "effect_background", "effect_background_ambient" -> Kind.PANEL;
                case "lit_progress" -> Kind.FLAME;
                case "burn_progress" -> Kind.ARROW;
                case "bubbles" -> Kind.BUBBLES;
                case "fuel_length" -> Kind.FUEL;
                case "brew_progress" -> Kind.BREW;
                default -> Kind.LEAVE;
            };
        }
        return switch (p) {
            case "popup/background", "social_interactions/background", "friends/background", "friends/background_dark", "dialog/background" -> Kind.PANEL;
            case "friends/button", "friends/button_highlighted", "friends/button_disabled" -> Kind.PLATE;
            case "friends/accept", "friends/accept_highlighted", "pending_invite/accept", "pending_invite/accept_highlighted" -> Kind.TICK;
            case "friends/reject", "friends/reject_highlighted", "friends/cancel", "pending_invite/reject", "pending_invite/reject_highlighted" -> Kind.CROSS;
            default -> Kind.LEAVE;
        };
    }

    /** A little warmth that comes and goes for something that has no widget to remember it. */
    private static float glow(int kind, float x, float y, boolean on) {
        long key = (long) kind << 40 ^ (long) Math.round(x) << 20 ^ Math.round(y) & 0xFFFFF;
        float[] v = GLOW.get(key);
        long f = Motion.frameId();
        if (v == null || f - v[1] > 30) {
            if (GLOW.size() > 600) {
                GLOW.clear();
            }
            v = new float[]{0, f, Motion.time()};
            GLOW.put(key, v);
        }
        if (v[1] != f || v[0] == 0) {
            v[0] = Motion.ease(v[0], on ? 1 : 0, 16);
            v[1] = f;
        }
        return v[0];
    }

    /** Returns true when it has been drawn here and the game's picture is not wanted. */
    public static boolean paint(GuiGraphicsExtractor g, Identifier id, float x, float y, float w, float h, int color) {
        if (busy || Atlas.off()) {
            return false;
        }
        Look l = look(id);
        if (l.kind == Kind.LEAVE) {
            return false;
        }
        if (l.kind == Kind.NOTHING) {
            return true;
        }
        busy = true;
        try {
            draw(g, l, x, y, w, h, (color >>> 24) / 255.0f);
        } finally {
            busy = false;
        }
        return true;
    }

    /** A picture of which only a part is shown, which is how the game draws progress. */
    public static boolean part(GuiGraphicsExtractor g, Identifier id, int fullW, int fullH, int u, int v, float x, float y, float w, float h) {
        if (busy || Atlas.off()) {
            return false;
        }
        Look l = look(id);
        switch (l.kind) {
            case FLAME -> flame(g, x - u, y - v, fullW, fullH, h / fullH);
            case ARROW -> arrow(g, x - u, y - v, fullW, fullH, w / fullW);
            case BUBBLES -> {
                Mesh m = Mesh.ink();
                for (int i = 0; i < 7; i++) {
                    float t = (Motion.wave() * 0.9f + Motion.hash(i)) % 1;
                    float bx = x + 2 + Motion.hash(i + 20) * 8;
                    m.arc(bx, y - v + fullH * (1 - t), 0.6f, 1.6f, 0, 6.2832f, Slab.alpha(Paints.COOL, (1 - t) * 0.9f));
                }
                m.draw(g);
            }
            case FUEL -> {
                Mesh m = Mesh.ink();
                m.rect(x - 1, y - 1, x + fullW + 1, y + fullH + 1, 0xC0050609);
                m.across(x, y, x + w, y + fullH, 0xFFFF8A2A, 0xFFFFD060);
                m.glow(x + w, y + 2, 7, 0x70FFB040);
                m.draw(g);
            }
            case BREW -> {
                Mesh m = Mesh.ink();
                m.rect(x + 3, y, x + 6, y + fullH, 0xA0050609);
                m.rect(x + 3.5f, y, x + 5.5f, y + h, Paints.COOL);
                m.glow(x + 4.5f, y + h, 6, 0x806FE3FF);
                m.draw(g);
            }
            case NOTHING -> {
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    /** Glowing chips that burn down inside a small grate. */
    static void flame(GuiGraphicsExtractor g, float x, float y, float w, float h, float share) {
        Mesh m = Mesh.ink();
        m.rect(x, y + h - 2, x + w, y + h, 0xFF14161C);
        m.glow(x + w * 0.5f, y + h * 0.6f, 11, Slab.alpha(0xFFFF8020, 0.7f * share));
        for (int i = 0; i < 5; i++) {
            float t = Motion.wave() * 5 + i * 1.7f;
            float tall = (h - 2) * share * (0.65f + 0.35f * (float) Math.sin(t) * Motion.idle());
            float cx = x + 1.5f + i * (w - 3) / 4;
            float wide = 1.7f;
            m.gradient(cx - wide, y + h - 2 - tall, cx + wide, y + h - 2, 0xFFFFE07A, 0xFFFF6A1E);
        }
        m.draw(g);
    }

    /** Four chevrons that light up one after another. */
    static void arrow(GuiGraphicsExtractor g, float x, float y, float w, float h, float share) {
        Mesh m = Mesh.ink();
        float cy = y + h * 0.5f;
        int n = 4;
        float step = (w - 6) / (n - 1);
        for (int i = 0; i < n; i++) {
            float on = Motion.clamp01(share * n - i);
            float cx = x + i * step;
            float r = Math.min(5, h * 0.36f);
            int c = Slab.mix(0xFF2A2E3A, Paints.WARM, on);
            chevron(m, cx + 2.5f, cy, r, 0, 1.9f, 0xC0050609, 1);
            chevron(m, cx + 2.5f, cy, r, 0, 1.7f, c, 0);
            if (on > 0 && on < 1) {
                m.glow(cx + 3, cy, 8, 0x80FFB040);
            }
        }
        m.draw(g);
    }

    /** @param way 0 right, 1 down, 2 left, 3 up */
    private static void chevron(Mesh m, float cx, float cy, float r, int way, float w, int color, float drop) {
        float a = way * 1.5708f;
        float c = (float) Math.cos(a);
        float s = (float) Math.sin(a);
        cy += drop;
        float tx = cx + c * r * 0.5f;
        float ty = cy + s * r * 0.5f;
        float bx = cx - c * r * 0.5f;
        float by = cy - s * r * 0.5f;
        m.line(bx - s * r, by + c * r, tx, ty, w, color);
        m.line(bx + s * r, by - c * r, tx, ty, w, color);
    }

    private static void draw(GuiGraphicsExtractor g, Look l, float x, float y, float w, float h, float alpha) {
        float cx = x + w * 0.5f;
        float cy = y + h * 0.5f;
        float hot = glow(l.kind.ordinal(), x, y, l.hot);
        switch (l.kind) {
            case PLATE -> {
                float on = l.on ? 1 : 0;
                Slab.draw(g, l.on ? Mats.COPPER : Mats.PANEL, x, y - hot, w, h, l.off ? 3 : 6 + hot * 4, l.off ? 0.32f : 0.6f + hot * 0.25f + on * 0.2f, 1, alpha);
                if (hot > 0.02f && !l.off) {
                    Mesh m = Mesh.ink();
                    float half = w * 0.5f * hot;
                    m.rect(cx - half, y + h - 1.4f - hot, cx + half, y + h - hot, Slab.alpha(Paints.WARM, hot * alpha));
                    m.gradient(cx - half, y + h * 0.4f, cx + half, y + h - 1.4f, 0, Slab.alpha(Paints.WARM, hot * 0.2f * alpha));
                    m.draw(g);
                }
            }
            case TAB -> {
                float on = glow(99, x, y, l.on);
                Slab.draw(g, l.on ? Mats.COPPER : Mats.PANEL, x + 1, y + 1 - on * 1.5f - hot, w - 2, h - 2, 1.5f + on * 1.5f, 0.5f + on * 0.32f + hot * 0.2f, 1, alpha);
                Mesh m = Mesh.ink();
                float half = (w - 4) * 0.5f * Math.max(on, hot * 0.6f);
                m.rect(cx - half, y + h - 3.4f, cx + half, y + h - 2, Slab.alpha(Paints.WARM, Math.max(on, hot)));
                if (on > 0.02f) {
                    m.gradient(x + 1, y + h * 0.4f, x + w - 1, y + h - 2, 0, Slab.alpha(Paints.WARM, 0.22f * on));
                }
                m.draw(g);
            }
            case BOOK -> {
                Slab.draw(g, Mats.PANEL, x, y - hot, w, h, 6 + hot * 4, 0.6f + hot * 0.25f, 1, alpha);
                Slab.cube(g, Mats.BOOKS, Mats.BOOKS, cx, cy - hot * 1.5f, 11 + hot * 2, 0.6f + hot * 1.2f, 0.5f, 1.2f + hot * 0.3f, alpha);
            }
            case CHECK -> {
                float on = glow(98, x, y, l.on);
                Mesh m = Mesh.ink();
                m.rect(x, y, x + w, y + h, 0xC0080A10);
                m.rect(x, y + h - 0.8f, x + w, y + h, 0x50FFFFFF);
                m.glow(cx, cy, Math.min(w, h) * 0.9f, Slab.alpha(0xFFFFB648, on * 0.55f + hot * 0.15f));
                m.draw(g);
                Mats mat = on > 0.5f ? Mats.LAMP : Mats.LAMP_OFF;
                Slab.cube(g, mat, mat, cx, cy, Math.min(w, h) * (0.62f + 0.08f * hot), 0.6f + on * 1.5708f + hot * 0.3f, 0.5f, 0.75f + on * 0.6f + hot * 0.15f, alpha);
            }
            case KNOB, KNOB_OFF -> {
                boolean live = l.kind == Kind.KNOB && !l.off;
                Slab.draw(g, live ? Mats.COPPER : Mats.PANEL, x, y, w, h, 6, live ? 1.0f : 0.5f, 1, alpha);
                Mesh m = Mesh.ink();
                for (int i = -1; i <= 1; i++) {
                    m.rect(x + 2.5f, cy + i * 2.4f - 0.4f, x + w - 2.5f, cy + i * 2.4f + 0.4f, 0x90000000);
                }
                m.draw(g);
            }
            case GROOVE -> {
                Mesh m = Mesh.ink();
                m.rect(cx - 1, y, cx + 1, y + h, 0x80050609);
                m.draw(g);
            }
            case FIELD -> {
                Mesh m = Mesh.ink();
                m.rect(x - 1, y - 1, x + w + 1, y + h + 1, 0xE0050609);
                m.gradient(x, y, x + w, y + h, 0xFF0B0D12, 0xFF171A22);
                m.rect(cx - w * 0.5f * Math.max(hot, l.off ? 0 : 0.0f), y + h - 1.4f, cx + w * 0.5f * hot, y + h, Paints.WARM);
                m.rect(x, y + h, x + w, y + h + 1, 0x40FFFFFF);
                m.draw(g);
            }
            case WELL -> {
                Mesh m = Mesh.ink();
                int tone = l.off ? 0xFF7A2A24 : 0xFF3E7A46;
                m.rect(x, y, x + w, y + h, 0xD80A0C12);
                m.gradient(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF14171F, 0xFF20242F);
                m.gradient(x + 1, cy, x + w - 1, y + h - 1, 0, Slab.alpha(tone, 0.55f));
                m.rect(x + 1, y + h - 1.6f, x + w - 1, y + h - 0.8f, Slab.mix(tone, Paints.WARM, hot));
                m.draw(g);
            }
            case PANEL -> {
                Slab.draw(g, Mats.TILES, x, y, w, h, 14, 0.45f, 1, alpha);
                Mesh m = Mesh.ink();
                m.gradient(x, y, x + w, y + h, 0x500A0C12, 0xA00A0C12);
                m.rect(x, y, x + w, y + 1, Slab.alpha(Paints.WARM, 0.5f));
                m.draw(g);
            }
            case NEXT, BACK, UP, DOWN -> {
                int way = l.kind == Kind.NEXT ? 0 : l.kind == Kind.DOWN ? 1 : l.kind == Kind.BACK ? 2 : 3;
                float r = Math.min(5.5f, Math.min(w, h) * 0.34f);
                float sway = hot * (1.2f + (float) Math.sin(Motion.wave() * 8) * 0.8f);
                float ox = way == 0 ? sway : way == 2 ? -sway : 0;
                float oy = way == 1 ? sway : way == 3 ? -sway : 0;
                // these sprites are 32 square with the arrow in its own corner for the up and down ones
                float ax = cx;
                float ay = cy;
                if (w == 32 && h == 32) {
                    ax = way == 0 ? cx : way == 2 ? x + 8 : x + 24;
                    ay = way == 3 ? y + 8 : way == 1 ? y + 24 : cy;
                }
                Mesh m = Mesh.ink();
                m.glow(ax, ay, r * 3, Slab.alpha(Paints.WARM, hot * 0.5f));
                chevron(m, ax + ox, ay + oy, r, way, 2.6f, 0xC0050609, 1);
                chevron(m, ax + ox, ay + oy, r, way, 2.2f, Slab.alpha(l.off ? 0xFF50535E : Slab.mix(Paints.TEXT, Paints.WARM, hot), alpha), 0);
                m.draw(g);
            }
            case CROSS, TICK, WRONG -> {
                Mesh m = Mesh.ink();
                float r = Math.min(5, Math.min(w, h) * 0.26f);
                int c = l.kind == Kind.TICK ? 0xFF7CF08A : l.kind == Kind.CROSS && !l.hot ? Paints.TEXT : 0xFFFF6A5A;
                m.glow(cx, cy, r * 3, Slab.alpha(c, 0.18f + hot * 0.3f));
                for (int k = 0; k < 2; k++) {
                    int cc = k == 0 ? 0xC0050609 : Slab.alpha(c, alpha);
                    float d = k == 0 ? 1 : 0;
                    if (l.kind == Kind.TICK) {
                        m.line(cx - r, cy + d, cx - r * 0.2f, cy + r * 0.8f + d, 2, cc);
                        m.line(cx - r * 0.2f, cy + r * 0.8f + d, cx + r, cy - r * 0.8f + d, 2, cc);
                    } else {
                        m.line(cx - r, cy - r + d, cx + r, cy + r + d, 2, cc);
                        m.line(cx - r, cy + r + d, cx + r, cy - r + d, 2, cc);
                    }
                }
                m.draw(g);
            }
            case LOCK, UNLOCK -> {
                float open = glow(97, x, y, l.kind == Kind.UNLOCK);
                Slab.draw(g, Mats.PANEL, x, y, w, h, 6 + hot * 4, l.off ? 0.35f : 0.6f + hot * 0.25f, 1, alpha);
                Mesh m = Mesh.ink();
                int c = l.off ? 0xFF80838E : Slab.mix(Paints.WARM, 0xFF8CFF9A, open);
                m.arc(cx + open * 2, cy - 1.5f - open * 1.5f, 2.6f, 4.0f, 3.1416f, 6.2832f, c);
                m.rect(cx - 4.5f, cy - 1, cx + 4.5f, cy + 6, c);
                m.rect(cx - 0.8f, cy + 1, cx + 0.8f, cy + 4, 0xFF14161C);
                m.draw(g);
            }
            case TOAST -> {
                Slab.draw(g, Mats.PANEL, x, y + 1, w, h - 3, 7, 0.62f, 1, 1);
                Mesh m = Mesh.ink();
                m.rect(x + 1, y + 2, x + w - 1, y + h - 3, 0x8A080A10);
                m.across(x, y + 1, x + w * 0.6f, y + h - 2, Slab.alpha(Paints.WARM, 0.28f), 0);
                m.rect(x, y + 1, x + 2, y + h - 2, Paints.WARM);
                float run = (Motion.wave() * 0.6f % 1.6f) * w;
                m.across(x + run - 30, y + 1, x + Math.min(run, w), y + 2, 0, run < w + 30 ? 0xA0FFFFFF : 0);
                m.glow(x + 16, cy, 17, 0x50FFC65A);
                m.draw(g);
            }
            case TIP -> {
                float x0 = x + 8;
                float y0 = y + 8;
                float x1 = x + w - 8;
                float y1 = y + h - 8;
                Slab.shadow(g, x0, y0, x1, y1, 1);
                Mesh m = Mesh.ink();
                m.gradient(x0, y0, x1, y1, 0xF41B1E29, 0xF40B0D13);
                m.gradient(x0, y0, x1, y0 + 14, 0x30FFC65A, 0);
                m.rect(x0, y1, x1, y1 + 2.4f, 0xFF050609);
                m.draw(g);
            }
            case TIP_FRAME -> {
                float x0 = x + 8;
                float y0 = y + 8;
                float x1 = x + w - 8;
                float y1 = y + h - 8;
                Mesh m = Mesh.ink();
                m.rect(x0, y0, x1, y0 + 1, Paints.WARM);
                m.rect(x0, y0, x0 + 1, y1, 0x40FFFFFF);
                m.rect(x1 - 1, y0, x1, y1, 0x50000000);
                m.rect(x0 - 1, y0 - 1, x0 + 3, y0 + 3, Paints.WARM);
                m.rect(x1 - 3, y1 - 1, x1 + 1, y1 + 3, 0xFF8A6A34);
                m.draw(g);
            }
            case RIM_TASK, RIM_GOAL, RIM_CHALLENGE -> {
                Mats mat = l.on ? l.kind == Kind.RIM_TASK ? Mats.COPPER : l.kind == Kind.RIM_GOAL ? Mats.GOLD : Mats.AMETHYST : Mats.PANEL;
                float in = l.kind == Kind.RIM_CHALLENGE ? 1 : 2;
                if (l.on) {
                    Mesh m = Mesh.ink();
                    m.glow(cx, cy, 20, 0x50FFC65A);
                    m.draw(g);
                }
                Slab.draw(g, mat, x + in, y + in, w - in * 2, h - in * 2, 5, l.on ? 0.95f : 0.55f, 1, 1);
                Mesh m = Mesh.ink();
                m.rect(x + in + 2, y + in + 2, x + w - in - 2, y + h - in - 2, 0x90080A10);
                m.draw(g);
            }
            case BAR, BAR_OFF -> {
                Slab.draw(g, l.kind == Kind.BAR ? Mats.COPPER : Mats.PANEL, x, y, w, h, 5, 0.62f, 1, 1);
                Mesh m = Mesh.ink();
                m.gradient(x, y, x + w, y + h, 0x30000000, 0x90000000);
                m.draw(g);
            }
            default -> {
            }
        }
    }

    // ---- whole pictures ------------------------------------------------------------------------------------------------

    /** Backgrounds that are files of their own rather than sprites. */
    public static boolean picture(GuiGraphicsExtractor g, Identifier id, float x0, float y0, float x1, float y1, float u0, float v0) {
        if (busy || Atlas.off() || !id.getNamespace().equals("minecraft")) {
            return false;
        }
        String p = id.getPath();
        if (!p.startsWith("textures/gui/")) {
            return false;
        }
        busy = true;
        try {
            if (p.startsWith("textures/gui/container/")) {
                if (p.endsWith("gamemode_switcher.png")) {
                    draw(g, new Look(Kind.PANEL, false, false, false), x0, y0, x1 - x0, y1 - y0, 1);
                    return true;
                }
                if (Minecraft.getInstance().gui.screen() instanceof AbstractContainerScreen<?> s) {
                    Packs.body(g, s, x0, y0, x1, y1);
                    return true;
                }
                return false;
            }
            switch (p) {
                case "textures/gui/header_separator.png", "textures/gui/inworld_header_separator.png" -> {
                    line(g, x0, x1, y0 + 1);
                    return true;
                }
                case "textures/gui/footer_separator.png", "textures/gui/inworld_footer_separator.png" -> {
                    line(g, x0, x1, y0);
                    return true;
                }
                case "textures/gui/tab_header_background.png" -> {
                    return true;
                }
                case "textures/gui/recipe_book.png" -> {
                    Slab.draw(g, Mats.SPRUCE, x0 + 1, y0 + 1, x1 - x0 - 2, y1 - y0 - 2, 16, 0.55f, 1, 1);
                    Mesh m = Mesh.ink();
                    m.rect(x0 + 6, y0 + 6, x1 - 6, y1 - 6, 0xB8080A10);
                    m.draw(g);
                    return true;
                }
                case "textures/gui/advancements/window.png" -> {
                    float w = 9;
                    Slab.draw(g, Mats.BRICKS, x0, y0, x1 - x0, 18, 14, 0.7f, 1, 1);
                    Slab.draw(g, Mats.BRICKS, x0, y1 - w, x1 - x0, w, 14, 0.6f, 1, 1);
                    Slab.draw(g, Mats.BRICKS, x0, y0 + 18, w, y1 - y0 - 18 - w, 10, 0.55f, 1, 1);
                    Slab.draw(g, Mats.BRICKS, x1 - w, y0 + 18, w, y1 - y0 - 18 - w, 10, 0.55f, 1, 1);
                    Mesh m = Mesh.ink();
                    m.gradient(x0 + w, y0 + 18, x1 - w, y0 + 28, 0xA0000000, 0);
                    m.rect(x0 + w, y0 + 17.4f, x1 - w, y0 + 18.4f, Slab.alpha(Paints.WARM, 0.7f));
                    m.draw(g);
                    return true;
                }
                default -> {
                    return false;
                }
            }
        } finally {
            busy = false;
        }
    }

    /** A thread of light that runs out from the middle. */
    private static void line(GuiGraphicsExtractor g, float x0, float x1, float y) {
        float c = (x0 + x1) * 0.5f;
        float half = (x1 - x0) * 0.42f;
        Mesh m = Mesh.ink();
        m.across(c - half, y - 0.4f, c, y + 0.4f, 0, Slab.alpha(Paints.WARM, 0.75f));
        m.across(c, y - 0.4f, c + half, y + 0.4f, Slab.alpha(Paints.WARM, 0.75f), 0);
        float s = (float) Math.sin(Motion.wave() * 0.7f) * half * 0.8f;
        m.glow(c + s, y, 16, 0x50FFC65A);
        m.draw(g);
    }

    /** Words that were written for grey or white paper. */
    public static int ink(int color) {
        if (Atlas.off()) {
            return color;
        }
        if (color == 0xFF404040) {
            return Paints.TEXT;
        }
        if (toast) {
            return color == 0xFF000000 ? Paints.SOFT : color == 0xFF500050 || color == -11534256 ? Paints.WARM : color;
        }
        return color;
    }
}
