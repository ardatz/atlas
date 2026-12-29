package atlas;

import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * What is on the screen while playing: a belt of loose stones that parts around the one in hand, two channels of
 * moving liquid for life and hunger, a bent horizon, and a crosshair that feels the target.
 */
public final class Play {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final Motion.Spring[] SLOT = new Motion.Spring[9];
    private static final Motion.Spring RISE = new Motion.Spring(0, 120, 20);
    private static final Motion.Spring OFF = new Motion.Spring(0, 200, 22);
    private static final float[] X = new float[9];
    private static int slotNow = -1;
    private static float beltLeft;
    private static float beltRight;
    private static float beltTop;
    private static long last;

    static {
        for (int i = 0; i < 9; i++) {
            SLOT[i] = new Motion.Spring(0, 420, 27);
        }
    }

    private Play() {
    }

    private static Player player() {
        return MC.getCameraEntity() instanceof Player p ? p : MC.player;
    }

    /** Laying out and stepping, once per frame before anything is drawn. */
    public static void step(GuiGraphicsExtractor g) {
        long f = Motion.frameId();
        if (last == f) {
            return;
        }
        if (f - last > 30) {
            RISE.snap(0);
        }
        last = f;
        // the belt steps back while a screen is open
        RISE.to(MC.gui.screen() == null || MC.gui.screen() instanceof HudEditor || MC.gui.screen().isInGameUi() && !(MC.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) ? 1 : 0);
        Player p = player();
        int sel = p == null ? 0 : p.getInventory().getSelectedSlot();
        if (sel != slotNow) {
            if (slotNow >= 0) {
                Sfx.hover();
            }
            slotNow = sel;
        }
        float total = 0;
        for (int i = 0; i < 9; i++) {
            float v = SLOT[i].to(i == sel ? 1 : 0);
            X[i] = total;
            total += 19 + v * 10;
        }
        beltLeft = (g.guiWidth() - total) * 0.5f;
        beltRight = beltLeft + total;
        for (int i = 0; i < 9; i++) {
            X[i] += beltLeft;
        }
        beltTop = g.guiHeight() - 25 + (1 - RISE.value) * 46;
    }

    /** How far the belt and what goes with it have sunk. */
    private static float sunk() {
        return (1 - RISE.value) * 46;
    }

    private static void open(GuiGraphicsExtractor g, Layout.Part p, float x, float y, float w, float h) {
        Layout.push(g, p, x, y - sunk(), w, h, sunk(), RISE.value);
    }

    /** The highest line the belt and everything on it reaches. */
    public static int above(GuiGraphicsExtractor g) {
        return g.guiHeight() - (narrow(g) ? 62 : 48);
    }

    private static boolean narrow(GuiGraphicsExtractor g) {
        return g.guiWidth() < 424;
    }

    // ---- belt --------------------------------------------------------------------------------------------------------

    public static void belt(GuiGraphicsExtractor g, DeltaTracker delta) {
        step(g);
        Player p = player();
        boolean made = Layout.editing;
        if (p == null && !made || RISE.value < 0.02f) {
            return;
        }
        boolean toLeft = p == null || p.getMainArm().getOpposite() == HumanoidArm.LEFT;
        Layout.Part.BELT.room(toLeft ? 28 : 0, toLeft ? 0 : 28);
        open(g, Layout.Part.BELT, beltLeft, beltTop - 18, beltRight - beltLeft, 42);
        if (!Layout.Part.BELT.moved()) {
            Mesh glow = Mesh.ink();
            glow.gradient(beltLeft - 60, g.guiHeight() - 46, beltRight + 60, g.guiHeight(), 0, 0x70000000);
            glow.draw(g);
        }
        for (int i = 0; i < 9; i++) {
            float v = SLOT[i].value;
            float w = 17 + v * 10;
            float d = (i - 4) / 4.0f;
            float y = beltTop - d * d * -2.0f - v * 9;
            stone(g, X[i] + 1, y, w, 18 + v * 9, v);
        }
        for (int i = 0; i < 9; i++) {
            float v = SLOT[i].value;
            float d = (i - 4) / 4.0f;
            float y = beltTop + d * d * 2.0f - v * 9;
            if (p != null) {
                item(g, delta, p, p.getInventory().getItem(i), X[i] + 1 + (17 + v * 10) * 0.5f, y + (18 + v * 9) * 0.5f, 1 + v * 0.42f, i + 1);
            }
            if (v > 0.2f) {
                Type.heavy(g, String.valueOf(i + 1), X[i] + 3, y - 3, 0.8f, Slab.alpha(Paints.WARM, v));
            }
        }
        ItemStack off = p == null ? ItemStack.EMPTY : p.getOffhandItem();
        float o = OFF.to(off.isEmpty() && !made ? 0 : 1);
        if (o > 0.02f) {
            float x = toLeft ? beltLeft - 28 : beltRight + 9;
            float y = beltTop + 1 + (1 - o) * 30;
            stone(g, x, y, 19, 19, 0);
            if (!off.isEmpty()) {
                item(g, delta, p, off, x + 9.5f, y + 9.5f, 1, 10);
            }
        }
        if (!made && MC.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR && MC.player != null) {
            float s = MC.player.getAttackStrengthScale(0);
            if (s < 1) {
                Mesh m = Mesh.ink();
                float x = X[slotNow] + 1;
                m.rect(x, beltTop - 12, x + 27 * s, beltTop - 10.5f, Paints.TEXT);
                m.draw(g);
            }
        }
        g.pose().popMatrix();
    }

    private static void stone(GuiGraphicsExtractor g, float x, float y, float w, float h, float v) {
        TextureAtlasSprite s = Mats.PANEL.sprite();
        if (s != null) {
            Mesh m = Mesh.stone();
            float d = 2.5f + v * 2;
            Slab.tile(m, s, x, y, x, y + h, x + w, y + h, x + w, y, w / 18, h / 18, Slab.alpha(Mats.PANEL.tint, 0.93f), 1.0f + v * 0.35f, 0.62f + v * 0.3f);
            Slab.tile(m, s, x, y + h, x + 1, y + h + d, x + w - 1, y + h + d, x + w, y + h, w / 18, 0.2f, Mats.PANEL.tint, 0.45f, 0.2f);
            m.draw(g);
        }
        Mesh i = Mesh.ink();
        i.rect(x, y, x + w, y + h, 0xFF06070B);
        i.rect(x + 0.67f, y + 0.67f, x + w - 0.67f, y + h - 0.67f, 0xFFA3AFC4);
        i.rect(x + 0.67f, y + 0.67f, x + w - 1.33f, y + h - 1.33f, 0xFF3A4150);
        i.gradient(x + 1.33f, y + 1.33f, x + w - 1.33f, y + h - 1.33f, 0xFF49526A, 0xFF717E98);
        i.gradient(x + 1.33f, y + 1.33f, x + w - 1.33f, y + 4, 0x50000000, 0);
        if (v > 0.02f) {
            i.gradient(x, y + h * 0.3f, x + w, y + h, 0, Slab.alpha(Paints.WARM, 0.35f * v));
            i.rect(x, y + h - 1.4f, x + w, y + h, Slab.alpha(Paints.WARM, Motion.clamp01(v)));
            i.glow(x + w * 0.5f, y + h, 22, Slab.alpha(Paints.WARM, 0.22f * v));
        }
        i.draw(g);
    }

    private static void item(GuiGraphicsExtractor g, DeltaTracker delta, Player p, ItemStack s, float cx, float cy, float scale, int seed) {
        if (s.isEmpty()) {
            return;
        }
        float pop = Math.max(0, s.getPopTime() - delta.getGameTimeDeltaPartialTick(false)) / 5.0f;
        g.pose().pushMatrix();
        g.pose().translate(cx, cy - pop * 5);
        g.pose().scale(scale * (1 + pop * 0.25f), scale * (1 + pop * 0.45f));
        g.pose().translate(-8, -8);
        g.item(p, s, 0, 0, seed);
        g.itemDecorations(MC.font, s, 0, 0);
        g.pose().popMatrix();
    }

    // ---- life and hunger -----------------------------------------------------------------------------------------------

    /** One channel of liquid. */
    private static final class Channel {
        final Motion.Spring level = new Motion.Spring(0, 90, 15);
        final Motion.Spring jolt = new Motion.Spring(0, 260, 11);
        float ghost;
        float hold;
        float lastValue = -1;
        String text = "";
        int textKey = Integer.MIN_VALUE;

        void draw(GuiGraphicsExtractor g, float x, float y, float w, float h, float share, float raw, int color, boolean fromRight,
                  float preview) {
            if (lastValue < 0) {
                level.snap(share);
                ghost = share;
            } else if (raw < lastValue - 0.01f) {
                jolt.kick(-60 * Math.min(1, (lastValue - raw) * 0.15f + 0.3f));
                hold = 0.35f;
            } else if (raw > lastValue + 0.01f) {
                jolt.kick(14);
            }
            lastValue = raw;
            level.to(share);
            jolt.to(0);
            hold -= Motion.dt();
            if (hold <= 0) {
                ghost = Math.max(share, ghost - Motion.dt() * 0.6f);
            }
            y += Math.clamp(jolt.value, -5, 5);
            Mesh m = Mesh.ink();
            m.rect(x - 1.3f, y - 1.3f, x + w + 1.3f, y + h + 1.3f, 0xD807080C);
            m.gradient(x, y, x + w, y + h, 0xFF10131B, 0xFF1C202B);
            float full = Motion.clamp01(level.value);
            float gx = Motion.clamp01(ghost);
            if (gx > full) {
                span(m, x, y, w, h, full, gx, fromRight, 0xC0FFF4E0);
            }
            if (preview > full) {
                float pulse = 0.35f + 0.25f * (float) Math.sin(Motion.time() * 5);
                span(m, x, y, w, h, full, Motion.clamp01(preview), fromRight, Slab.alpha(color, pulse));
            }
            m.draw(g);
            TextureAtlasSprite s = Mats.WATER.sprite();
            if (s != null && full > 0) {
                Mesh q = Mesh.stone();
                float len = w * full;
                int n = Math.max(1, (int) Math.ceil(len / 6));
                float slosh = Math.abs(level.speed) * 3 + 0.5f;
                for (int i = 0; i < n; i++) {
                    float a = i * 6;
                    float b = Math.min(len, a + 6);
                    float x0 = fromRight ? x + w - b : x + a;
                    float x1 = fromRight ? x + w - a : x + b;
                    float ya = y + 1 + (float) Math.sin(Motion.time() * 3.1f + x0 * 0.28f) * slosh * Motion.idle();
                    float yb = y + 1 + (float) Math.sin(Motion.time() * 3.1f + x1 * 0.28f) * slosh * Motion.idle();
                    float u = (i % 3) / 3.0f;
                    float du = s.getU1() - s.getU0();
                    float u0 = s.getU0() + du * u;
                    float u1 = u0 + du * 0.33f;
                    int top = Slab.mix(color, 0xFFFFFFFF, 0.12f);
                    int low = Slab.mix(color, 0xFF000000, 0.15f);
                    q.vertex(x0, Math.max(y, ya), u0, s.getV0(), top);
                    q.vertex(x0, y + h, u0, s.getV1(), low);
                    q.vertex(x1, y + h, u1, s.getV1(), low);
                    q.vertex(x1, Math.max(y, yb), u1, s.getV0(), top);
                }
                q.draw(g);
            }
            Mesh t = Mesh.ink();
            if (full > 0) {
                float edge = fromRight ? x + w * (1 - full) : x + w * full;
                span(t, x, y, w, h, 0, full, fromRight, Slab.alpha(color, 0.42f));
                t.rect(edge - 0.6f, y, edge + 0.6f, y + h, 0xC0FFFFFF);
            }
            t.rect(x, y, x + w, y + 1, 0x38FFFFFF);
            for (int i = 1; i < 10; i++) {
                t.rect(x + w * i / 10 - 0.33f, y + h - 3, x + w * i / 10 + 0.33f, y + h, 0x70000000);
            }
            t.draw(g);
        }

        float shift() {
            return Math.clamp(jolt.value, -5, 5);
        }

        private static void span(Mesh m, float x, float y, float w, float h, float a, float b, boolean right, int c) {
            if (right) {
                m.rect(x + w * (1 - b), y, x + w * (1 - a), y + h, c);
            } else {
                m.rect(x + w * a, y, x + w * b, y + h, c);
            }
        }
    }

    /** Hearts or haunches one by one, each with its own small life. */
    private static final class Beads {
        private final boolean meat;
        private float[] fill = new float[0];
        private float[] pop = new float[0];
        private float before = -1;
        private float wave = 9;
        float sated;

        Beads(boolean meat) {
            this.meat = meat;
        }

        void reset() {
            before = -1;
        }

        /** How much height so many of them take. */
        static float height(float max, float gold) {
            int rows = (Math.min(200, (int) Math.ceil(max / 2) + (int) Math.ceil(gold / 2)) + 9) / 10;
            return 12 + (rows - 1) * (rows <= 2 ? 10.5f : Math.max(3.2f, 21.0f / (rows - 1)));
        }

        /** Returns the highest line it reached. */
        float draw(GuiGraphicsExtractor g, float x, float y, float w, float value, float max, float gold, int color, boolean fromRight, boolean shiver,
                   int gain) {
            int plain = (int) Math.ceil(max / 2);
            int n = Math.min(200, plain + (int) Math.ceil(gold / 2));
            if (fill.length < n) {
                fill = java.util.Arrays.copyOf(fill, n);
                pop = java.util.Arrays.copyOf(pop, n);
            }
            boolean first = before < 0;
            if (!first && value > before + 0.01f) {
                wave = 0; // a ripple runs along them when life comes back
            }
            before = value;
            wave += Motion.dt() * 22;
            int rows = (n + 9) / 10;
            float gap = rows <= 2 ? 10.5f : Math.max(3.2f, 21.0f / (rows - 1));
            float step = (w - 11) / 9;
            Mesh m = Mesh.ink();
            for (int i = n - 1; i >= 0; i--) {
                boolean golden = i >= plain;
                float have = golden ? gold - (i - plain) * 2 : value - i * 2;
                float want = Math.clamp((float) Math.ceil(have), 0, 2) * 0.5f;
                if (first) {
                    fill[i] = want;
                    pop[i] = 0;
                } else if (want < fill[i] - 0.3f && pop[i] <= 0.05f) {
                    pop[i] = -1; // lost: it flinches
                } else if (want > fill[i] + 0.3f && pop[i] >= -0.05f && pop[i] < 0.05f) {
                    pop[i] = 1; // back: it swells
                }
                fill[i] = Motion.reduced() ? want : Motion.ease(fill[i], want, 13);
                if (Math.abs(fill[i] - want) < 0.02f) {
                    fill[i] = want;
                }
                pop[i] = Motion.ease(pop[i], 0, 6);
                int column = i % 10;
                int row = i / 10;
                float cx = fromRight ? x + w - 5.5f - column * step : x + 5.5f + column * step;
                float cy = y + 5 - row * gap;
                if (!Motion.reduced()) {
                    if (shiver) {
                        cy += (float) Math.sin(Motion.time() * 27 + i * 2.3f) * 0.75f;
                    }
                    float d = wave - column;
                    if (d > 0 && d < 3) {
                        cy -= (float) Math.sin(d / 3 * Math.PI) * 2.6f;
                    }
                    cy -= pop[i] * 2;
                }
                float size = 11.6f * (1 + Math.abs(pop[i]) * 0.35f);
                float turn = pop[i] * 1.2f + (float) Math.sin(Motion.time() * 0.9f + i * 0.5f) * 0.22f * Motion.idle();
                int c = golden ? 0xFFFFC22E : color;
                c = Slab.mix(c, 0xFFFFFFFF, Math.max(0, -pop[i]) * 0.8f);
                if (meat) {
                    if (gain > 0 && fill[i] < 1 && value + gain > i * 2) {
                        float pulse = 0.35f + 0.25f * (float) Math.sin(Motion.time() * 5);
                        Icons.haunch(m, cx, cy, size, turn, Math.min(1, (value + gain - i * 2) * 0.5f), Slab.alpha(c, pulse));
                        if (fill[i] <= 0) {
                            continue;
                        }
                    }
                    if (sated > i * 2) {
                        Icons.halo(m, cx, cy, size, turn, Math.min(1, (float) Math.ceil(sated - i * 2) * 0.5f), glow());
                    }
                    Icons.haunch(m, cx, cy, size, turn, fill[i], c);
                } else {
                    Icons.heart(m, cx, cy, size, turn, fill[i], c);
                }
            }
            m.draw(g);
            return y - 2 - (rows - 1) * gap;
        }
    }

    private static final Beads HEARTS = new Beads(false);
    private static final Beads MEALS = new Beads(true);
    private static final Beads MOUNTS = new Beads(false);
    private static final Channel LIFE = new Channel();
    private static final Channel FOOD = new Channel();
    private static final Channel MOUNT = new Channel();
    private static final Motion.Spring AIR = new Motion.Spring(0, 160, 20);
    private static final Motion.Spring GOLD = new Motion.Spring(0, 120, 18);

    private static String number(float v) {
        float r = Math.round(v * 2) / 2.0f;
        return r == (int) r ? String.valueOf((int) r) : String.valueOf(r);
    }

    public static void vitals(GuiGraphicsExtractor g) {
        step(g);
        Player p = player();
        boolean made = Layout.editing;
        if (p == null && !made || RISE.value < 0.02f) {
            return;
        }
        boolean narrow = narrow(g);
        float w = narrow ? 88 : Math.min(108, beltLeft - 46);
        float h = 10;
        float y = narrow ? beltTop - 24 : beltTop + 7;
        float cx = g.guiWidth() * 0.5f;
        float lx = narrow ? cx - 8 - w : beltLeft - 34 - w;
        float rx = narrow ? cx + 8 : beltRight + 34;

        boolean ill = !made && (p.hasEffect(MobEffects.WITHER) || p.hasEffect(MobEffects.POISON));
        boolean queasy = !made && p.hasEffect(MobEffects.HUNGER);
        float health = made ? 15 : Math.max(0, p.getHealth());
        float max = made ? 20 : Math.max((float) p.getAttributeValue(Attributes.MAX_HEALTH), Math.max(1, health));
        float gold = made ? 4 : p.getAbsorptionAmount();
        int color = made ? 0xFFF0353F : p.hasEffect(MobEffects.WITHER) ? 0xFF4A3F4E : p.hasEffect(MobEffects.POISON) ? 0xFF8BC43A : p.isFullyFrozen() ? 0xFF7FD6FF : 0xFFF0353F;
        float low = health <= max * 0.25f ? 0.5f + 0.5f * (float) Math.sin(Motion.time() * 9) : 0;
        LivingEntity mount = !made && p.getVehicle() instanceof LivingEntity v && v.showVehicleHealth() ? v : null;
        boolean ridden = made || mount != null;
        float mh = made ? 22 : mount == null ? 0 : Math.max(0, mount.getHealth());
        float mm = made ? 30 : mount == null ? 1 : Math.max(1, mount.getMaxHealth());
        int food = made ? 16 : p.getFoodData().getFoodLevel();
        float fed = !Atlas.Set.SATURATION.on() ? 0 : made ? 9 : p.getFoodData().getSaturationLevel();
        FoodProperties held = made ? null : p.getMainHandItem().get(DataComponents.FOOD);
        if (held == null && !made) {
            held = p.getOffhandItem().get(DataComponents.FOOD);
        }
        int meat = queasy ? 0xFF7F9A3C : 0xFFC8743A;
        if (Atlas.Set.ICONS.on()) {
            float tall = Beads.height(max, gold);
            open(g, Layout.Part.HEALTH, lx - 1, y + 11 - tall, w + 2, tall);
            float left = HEARTS.draw(g, lx, y, w, health, max, gold, color, false, low > 0 || ill, 0);
            g.pose().popMatrix();
            MEALS.sated = fed;
            open(g, Layout.Part.HUNGER, rx - 1, y - 1, w + 2, 12);
            float right = MEALS.draw(g, rx, y, w, food, 20, 0, meat, true, food <= 6, held != null ? held.nutrition() : 0);
            g.pose().popMatrix();
            armour(g, p, lx, left - 2, w);
            if (ridden) {
                tall = Beads.height(mm, 0);
                open(g, Layout.Part.MOUNT, rx - 1, right + 3 - tall, w + 2, tall);
                right = MOUNTS.draw(g, rx, right - 8, w, mh, mm, 0, 0xFFE8604A, true, false, 0);
                g.pose().popMatrix();
            } else {
                MOUNTS.reset();
            }
            air(g, p, rx, right - 1, w);
            return;
        }
        open(g, Layout.Part.HEALTH, lx - 14, y - 4, w + 16, 16);
        LIFE.draw(g, lx, y, w, h, health / max, health, Slab.mix(color, 0xFFFFFFFF, low * 0.35f), false, 0);
        float ga = GOLD.to(Math.min(1, gold / max));
        if (ga > 0.01f) {
            Mesh m = Mesh.ink();
            m.rect(lx, y - 3.4f, lx + w * ga, y - 1.6f, 0xFFFFC93C);
            m.glow(lx + w * ga, y - 2.5f, 6, 0x60FFC93C);
            m.draw(g);
        }
        float rate = 1.1f + (1 - health / max) * 2.2f; // the heart hurries when there is less of it
        float beat = (float) Math.pow(Math.max(0, Math.sin(Motion.time() * rate * 3.1f)), 8) * Motion.idle();
        Mesh ends = Mesh.ink();
        ends.glow(lx - 6, y + 5, 13 + beat * 6, Slab.alpha(color, 0.35f));
        Icons.heart(ends, lx - 6, y + 5 + LIFE.shift(), 15 + beat * 3.4f, (float) Math.sin(Motion.time() * 1.3f) * 0.5f * Motion.idle(), 1, color);
        ends.draw(g);
        if (Atlas.Set.NUMBERS.on()) {
            int key = Math.round(health * 2) * 4096 + Math.round(gold * 2);
            if (key != LIFE.textKey) {
                LIFE.textKey = key;
                LIFE.text = number(health) + (gold > 0 ? " +" + number(gold) : "");
            }
            Type.heavy(g, LIFE.text, lx + 6, y + 1.6f, 1.0f, 0xFFFFFFFF);
        }
        g.pose().popMatrix();

        open(g, Layout.Part.HUNGER, rx - 2, y - 4, w + 16, 16);
        float after = held != null && food < 20 ? Math.min(20, food + held.nutrition()) / 20.0f : 0;
        float full = Atlas.Set.SATURATION.on() ? SATED.to(Math.min(1, fed / 20.0f)) : 0;
        int gild = glow();
        if (full > 0.004f) { // hidden hunger gilds the edge of the bar and the haunch at its end
            Mesh m = Mesh.ink();
            m.rect(rx + w * (1 - full) - 1.2f, y - 1.6f, rx + w + 1.6f, y + h + 1.6f, gild);
            m.glow(rx + w * (1 - full), y + h * 0.5f, 7, Slab.alpha(gild, 0.4f));
            m.draw(g);
        }
        FOOD.draw(g, rx, y, w, h, food / 20.0f, food, queasy ? 0xFF8E9A45 : 0xFFF29A2C, true, after);
        ends = Mesh.ink();
        float hop = Math.max(0, FOOD.jolt.value) * 0.6f;
        Icons.halo(ends, rx + w + 6, y + 5 - hop, 15, (float) Math.sin(Motion.time() * 1.1f + 2) * 0.5f * Motion.idle(), full > 0.004f ? Math.max(0.12f, full) : 0, gild);
        Icons.haunch(ends, rx + w + 6, y + 5 - hop, 15, (float) Math.sin(Motion.time() * 1.1f + 2) * 0.5f * Motion.idle(), 1, meat);
        ends.draw(g);
        if (Atlas.Set.NUMBERS.on()) {
            if (food != FOOD.textKey) {
                FOOD.textKey = food;
                FOOD.text = String.valueOf(food);
            }
            Type.heavy(g, FOOD.text, rx + w - 6, y + 1.6f, 1.0f, 0xFFFFFFFF, 1);
        }
        g.pose().popMatrix();
        armour(g, p, lx, y - (ga > 0.01f ? 7 : 5), w);
        float up = y - 5;
        if (ridden) {
            open(g, Layout.Part.MOUNT, rx - 2, y - 13, w + 4, 11);
            MOUNT.draw(g, rx, y - 11, w, 7, mh / mm, mh, 0xFFE8604A, true, 0);
            Type.heavy(g, number(mh), rx + w - 4, y - 11.2f, 0.85f, 0xFFFFFFFF, 1);
            g.pose().popMatrix();
            up -= 11;
        } else {
            MOUNT.lastValue = -1;
        }
        air(g, p, rx, up, w);
    }

    private static final Motion.Spring SATED = new Motion.Spring(0, 90, 18);

    private static int glow() {
        return Slab.mix(0xFFFFD23C, 0xFFFFF3B0, 0.5f + 0.5f * (float) Math.sin(Motion.time() * 2.4f) * Motion.idle());
    }

    private static void air(GuiGraphicsExtractor g, Player p, float rx, float up, float w) {
        boolean made = Layout.editing;
        int most = made ? 300 : p.getMaxAirSupply();
        int air = made ? 190 : Math.min(p.getAirSupply(), most);
        float wet = AIR.to(made || p.isEyeInFluid(net.minecraft.tags.FluidTags.WATER) || air < most ? 1 : 0);
        if (wet > 0.03f) {
            float left = Math.max(0, air) / (float) Math.max(1, most) * 10;
            open(g, Layout.Part.AIR, rx + w - 8 - (w - 8), up - 6, w, 8);
            Mesh m = Mesh.ink();
            for (int i = 0; i < 10; i++) {
                float on = Motion.clamp01(left - i);
                float bx = rx + w - 4 - i * (w - 8) / 9;
                float by = up - 2 + (float) Math.sin(Motion.time() * 4 + i) * 0.9f * Motion.idle();
                float r = (1.4f + on * 1.6f) * wet;
                m.arc(bx, by, r - 0.9f, r, 0, 6.2832f, Slab.alpha(Paints.COOL, wet * (0.25f + on * 0.75f)));
                if (on > 0.5f) {
                    m.rect(bx - 1.3f, by - 1.5f, bx - 0.4f, by - 0.6f, Slab.alpha(0xFFFFFFFF, wet));
                }
            }
            m.draw(g);
            g.pose().popMatrix();
        }
    }

    private static final EquipmentSlot[] WORN = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private static void armour(GuiGraphicsExtractor g, Player p, float x, float y, float w) {
        boolean made = Layout.editing;
        int armour = made ? 15 : p.getArmorValue();
        if (armour <= 0) {
            return;
        }
        // each piece worn is one chestplate in its own metal; the line says how much it protects
        open(g, Layout.Part.ARMOUR, x - 2, y - 9, w + 2, 12);
        float at = x + 4;
        Mesh icons = Mesh.ink();
        for (EquipmentSlot e : WORN) {
            if (made) {
                Icons.plate(icons, at, y - 2.8f, 11, (float) Math.sin(Motion.time() * 1.2f + at) * 0.3f * Motion.idle(), e == EquipmentSlot.HEAD ? 0xFFFFC93C : 0xFFD5DCE8);
                at += 12.5f;
                continue;
            }
            ItemStack s = p.getItemBySlot(e);
            if (s.isEmpty()) {
                continue;
            }
            float worn = s.isDamageableItem() ? 1 - s.getDamageValue() / (float) s.getMaxDamage() : 1;
            int color = metal(s);
            if (worn < 0.12f) {
                color = Slab.mix(color, 0xFFFF4030, 0.5f + 0.5f * (float) Math.sin(Motion.time() * 8));
            }
            Icons.plate(icons, at, y - 2.8f, 11, (float) Math.sin(Motion.time() * 1.2f + at) * 0.3f * Motion.idle(), color);
            at += 12.5f;
        }
        icons.draw(g);
        float share = Math.min(1, armour / 20.0f);
        Mesh m = Mesh.ink();
        m.rect(at, y - 2, x + w, y, 0xA0101218);
        m.rect(at, y - 2, at + (x + w - at) * share, y, 0xFFD5DCE8);
        m.draw(g);
        g.pose().popMatrix();
    }

    private static final Map<Object, Integer> METAL = new IdentityHashMap<>();

    private static int metal(ItemStack s) {
        return METAL.computeIfAbsent(s.getItem(), i -> {
            String n = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
            return n.startsWith("diamond") ? 0xFF3FD8CC : n.startsWith("gold") ? 0xFFF7CF3A : n.startsWith("netherite") ? 0xFF5D5560
                    : n.startsWith("copper") ? 0xFFD9774B : n.startsWith("leather") ? 0xFF9A5B34 : n.startsWith("turtle") ? 0xFF47B04A
                    : n.startsWith("chainmail") ? 0xFF8E949E : 0xFFD4D7DC;
        });
    }

    // ---- experience ----------------------------------------------------------------------------------------------------

    private static final Motion.Spring XP = new Motion.Spring(0, 80, 16);
    private static final Motion.Spring LEVEL = new Motion.Spring(0, 260, 12);
    private static int level = -1;
    private static String levelText = "";

    public static void experience(GuiGraphicsExtractor g) {
        step(g);
        LocalPlayer p = MC.player;
        boolean made = Layout.editing;
        if (p == null && !made || RISE.value < 0.02f) {
            return;
        }
        float y = beltTop + 22.4f;
        var ride = made ? null : p.jumpableVehicle();
        boolean jump = ride != null && (p.getJumpRidingScale() > 0 || ride.getJumpCooldown() > 0);
        if (!jump && !made && !MC.gameMode.hasExperience()) {
            return;
        }
        int reached = made ? 24 : p.experienceLevel;
        if (reached != level) {
            if (level >= 0 && reached > level) {
                LEVEL.kick(16);
            }
            level = reached;
            levelText = String.valueOf(level);
            XP.snap(0);
        }
        float share = jump ? p.getJumpRidingScale() : XP.to(made ? 0.6f : p.experienceProgress);
        LEVEL.to(0);
        int color = jump ? 0xFF6FC8FF : 0xFF7CFF5A;
        open(g, Layout.Part.XP, beltLeft + 1, y - 1, beltRight - beltLeft - 2, 3.4f);
        Mesh m = Mesh.ink();
        float w = beltRight - beltLeft - 2;
        m.rect(beltLeft + 1, y, beltLeft + 1 + w, y + 1.7f, 0xB0101410);
        float end = beltLeft + 1 + w * Motion.clamp01(share);
        m.across(beltLeft + 1, y, end, y + 1.7f, Slab.mix(color, 0xFF103010, 0.55f), color);
        m.glow(end, y + 0.8f, 7, Slab.alpha(color, 0.6f));
        float run = beltLeft + 1 + w * ((Motion.time() * 0.35f) % 1.0f);
        if (run < end) {
            m.rect(run, y, Math.min(end, run + 5), y + 1.7f, 0x90FFFFFF);
        }
        m.draw(g);
        g.pose().popMatrix();
        if (level > 0 && (made || MC.gameMode.hasExperience())) {
            boolean narrow = narrow(g);
            float s = 1.15f + Math.max(0, LEVEL.value) * 0.5f;
            float x = narrow ? g.guiWidth() * 0.5f : beltLeft - 17;
            float ly = narrow ? beltTop - 24 : beltTop + 6;
            if (!narrow && OFF.value > 0.1f && (p == null || p.getMainArm() == HumanoidArm.RIGHT)) {
                ly = beltTop - 10;
                x = beltLeft - 18;
            }
            open(g, Layout.Part.LEVEL, x - 9, ly - 1, 18, 11);
            Type.heavy(g, levelText, x, ly - s * 3.6f + 4.5f, s, 0xFF9CFF78, 0.5f);
            g.pose().popMatrix();
        }
    }

    // ---- name of what is in the hand ---------------------------------------------------------------------------------

    private static ItemStack named = ItemStack.EMPTY;
    private static float namedAt;

    public static void itemName(GuiGraphicsExtractor g, int timer, ItemStack stack) {
        if (timer <= 0 || stack.isEmpty()) {
            named = ItemStack.EMPTY;
            return;
        }
        if (!ItemStack.isSameItemSameComponents(named, stack)) {
            named = stack.copy();
            namedAt = Motion.time();
        }
        float in = Motion.reduced() ? 1 : Motion.outBack((Motion.time() - namedAt) / 0.28f);
        float a = Math.min(1, timer / 10.0f);
        name(g, Component.empty().append(stack.getHoverName()).withStyle(stack.getRarity().color()), in, a);
    }

    private static void name(GuiGraphicsExtractor g, Component name, float in, float a) {
        int w = MC.font.width(name);
        Layout.push(g, Layout.Part.NAME, (g.guiWidth() - w * 1.15f) * 0.5f - 6, above(g) - 15, w * 1.15f + 12, 15);
        g.pose().translate(g.guiWidth() * 0.5f, above(g) - 12 + (1 - in) * 9);
        g.pose().scale(1.15f, 1.15f * Math.clamp(in, 0.05f, 1.2f));
        Mesh m = Mesh.ink();
        m.across(-w * 0.5f - 18, -2, 0, 11, 0, Slab.alpha(0x90080A10, a));
        m.across(0, -2, w * 0.5f + 18, 11, Slab.alpha(0x90080A10, a), 0);
        m.draw(g);
        g.text(MC.font, name, -w / 2, 1, Slab.alpha(-1, a), true);
        g.pose().popMatrix();
    }

    // ---- crosshair -----------------------------------------------------------------------------------------------------

    private static final Motion.Spring SPREAD = new Motion.Spring(0, 260, 20);
    private static final Motion.Spring AIM = new Motion.Spring(0, 380, 22);
    private static final Motion.Spring SEEN = new Motion.Spring(1, 300, 26);
    private static final Motion.Spring DIG = new Motion.Spring(0, 200, 22);
    private static float strengthSeen = 1;
    private static final Motion.Spring READY = new Motion.Spring(0, 240, 14);

    public static void crosshair(GuiGraphicsExtractor g, boolean visible) {
        LocalPlayer p = MC.player;
        if (p == null) {
            return;
        }
        float see = SEEN.to(visible ? 1 : 0);
        if (see < 0.03f) {
            return;
        }
        boolean foe = MC.crosshairPickEntity instanceof LivingEntity e && e.isAlive();
        boolean block = MC.hitResult != null && MC.hitResult.getType() == HitResult.Type.BLOCK;
        float move = (float) Math.min(1, p.getDeltaMovement().horizontalDistance() * 3.2) + (p.onGround() ? 0 : 0.5f);
        float open = SPREAD.to(p.isCrouching() ? -0.4f : move);
        float aim = AIM.to(foe ? 1 : 0);
        float dig = DIG.to(MC.gameMode.isDestroying() ? (MC.gameMode.getDestroyStage() + 1) / 10.0f : 0);
        float cx = g.guiWidth() * 0.5f;
        float cy = g.guiHeight() * 0.5f;
        int color = Slab.alpha(Slab.mix(0xFFFFFFFF, 0xFFFF7A5C, Motion.clamp01(aim)), see * (block || foe ? 0.95f : 0.75f));
        int dark = Slab.alpha(0xFF000000, see * 0.45f);
        float gap = 2.2f + open * 2.6f + (1 - see) * 9;
        float len = 3.2f - aim * 0.8f;
        float turn = aim * 0.785f + (1 - see) * 1.5f;
        g.pose().pushMatrix();
        g.pose().translate(cx, cy);
        g.pose().rotate(turn);
        Mesh m = Mesh.ink();
        for (int i = 0; i < 4; i++) {
            float dx = i == 0 ? 1 : i == 1 ? -1 : 0;
            float dy = i == 2 ? 1 : i == 3 ? -1 : 0;
            float x0 = dx * gap - Math.abs(dy) * 0.5f;
            float y0 = dy * gap - Math.abs(dx) * 0.5f;
            float x1 = dx * (gap + len) + Math.abs(dy) * 0.5f;
            float y1 = dy * (gap + len) + Math.abs(dx) * 0.5f;
            m.rect(Math.min(x0, x1) - 0.4f, Math.min(y0, y1) - 0.4f, Math.max(x0, x1) + 0.4f, Math.max(y0, y1) + 0.4f, dark);
            m.rect(Math.min(x0, x1), Math.min(y0, y1), Math.max(x0, x1), Math.max(y0, y1), color);
        }
        m.rect(-0.95f, -0.95f, 0.95f, 0.95f, dark);
        m.rect(-0.55f, -0.55f, 0.55f, 0.55f, color);
        m.draw(g);
        g.pose().popMatrix();
        Mesh r = Mesh.ink();
        if (MC.options.attackIndicator().get() == AttackIndicatorStatus.CROSSHAIR) {
            float s = p.getAttackStrengthScale(0);
            if (s >= 1 && strengthSeen < 1 && p.getCurrentItemAttackStrengthDelay() > 5) {
                READY.kick(20);
            }
            strengthSeen = s;
            float pop = Math.max(0, READY.to(0));
            if (s < 1) {
                r.arc(cx, cy, 9, 10.2f, -1.5708f, 4.712f, Slab.alpha(0xFF000000, 0.30f * see));
                r.arc(cx, cy, 9, 10.2f, -1.5708f, -1.5708f + 6.2832f * s, Slab.alpha(Paints.WARM, 0.95f * see));
            } else if (pop > 0.02f) {
                r.arc(cx, cy, 9 + pop * 5, 10 + pop * 5, 0, 6.2832f, Slab.alpha(Paints.WARM, Math.min(1, pop * 2) * see));
            }
        }
        if (dig > 0.03f) {
            for (int i = 0; i < 10; i++) { // ten chips fall into place round the target
                float on = Motion.clamp01(dig * 10 - i);
                if (on > 0.02f) {
                    float a = i * 0.62832f - 1.5708f;
                    float d = 13.5f + (1 - on) * 5;
                    r.rect(cx + (float) Math.cos(a) * d - 1.1f, cy + (float) Math.sin(a) * d - 1.1f, cx + (float) Math.cos(a) * d + 1.1f,
                            cy + (float) Math.sin(a) * d + 1.1f, Slab.alpha(0xFFFFFFFF, on * 0.9f));
                }
            }
        }
        r.draw(g);
    }

    // ---- horizon -------------------------------------------------------------------------------------------------------

    private static final String[] POINTS = {"yon.G", "yon.B", "yon.K", "yon.D"};
    private static float lookYaw;
    private static boolean lookSet;
    private static float horizonEnd;

    /** How far down the horizon reaches; boss banners hang under it. */
    public static float horizonEnd() {
        return horizonEnd;
    }

    public static void horizon(GuiGraphicsExtractor g, float partial) {
        LocalPlayer p = MC.player;
        horizonEnd = 4;
        boolean made = p == null || MC.level == null;
        if (made && !Layout.editing || MC.debugEntries.isOverlayVisible() && !Layout.editing || !Atlas.Set.HORIZON.on()) {
            return;
        }
        float yaw = made ? (float) Math.sin(Motion.time() * 0.3f) * 40 : MC.gameRenderer.mainCamera().yRot();
        // it trails the head a little, like something with weight
        lookYaw = lookSet && !Motion.reduced() ? lookYaw + Mth.wrapDegrees(yaw - lookYaw) * (1 - (float) Math.exp(-Motion.dt() * 22)) : yaw;
        lookSet = true;
        float cx = g.guiWidth() * 0.5f;
        float half = Math.min(130, g.guiWidth() * 0.24f);
        float y = 12;
        horizonEnd = Layout.Part.COMPASS.moved() ? 4 : 30;
        Layout.push(g, Layout.Part.COMPASS, cx - half, 3, half * 2, 27);
        Mesh m = Mesh.ink();
        m.across(cx - half, y - 9, cx, y + 7, 0, 0x5A000000);
        m.across(cx, y - 9, cx + half, y + 7, 0x5A000000, 0);
        for (int d = -90; d <= 90; d += 5) {
            float deg = Math.round(lookYaw / 5) * 5 + d;
            float off = Mth.wrapDegrees(deg - lookYaw) / 80.0f;
            if (Math.abs(off) >= 1 || Math.round(deg) % 90 == 0) {
                continue;
            }
            float x = bend(cx, half, off);
            float drop = off * off * 6;
            float a = (1 - Math.abs(off)) * (Math.round(deg) % 45 == 0 ? 0.95f : 0.5f);
            float len = Math.round(deg) % 45 == 0 ? 5 : Math.round(deg) % 15 == 0 ? 3.5f : 2;
            m.rect(x - 0.4f, y + drop - len, x + 0.4f, y + drop, Slab.alpha(0xFFFFFFFF, a));
        }
        m.rect(cx - 0.5f, y + 2, cx + 0.5f, y + 5, Paints.WARM);
        m.draw(g);
        for (int i = 0; i < 4; i++) {
            float off = Mth.wrapDegrees(i * 90 - lookYaw) / 80.0f;
            if (Math.abs(off) < 1) {
                Type.heavy(g, AtlasLang.t(POINTS[i]), bend(cx, half, off), y + off * off * 6 - 7, 1.15f,
                        Slab.alpha(i == 2 ? Paints.WARM : Paints.TEXT, 1 - Math.abs(off)), 0.5f);
            }
        }
        if (made) {
            g.pose().popMatrix();
            return;
        }
        double px = Mth.lerp(partial, p.xo, p.getX());
        double pz = Mth.lerp(partial, p.zo, p.getZ());
        List<AtlasCompass.Flag> flags = AtlasCompass.flags();
        for (int i = 0; i < flags.size(); i++) {
            AtlasCompass.Flag f = flags.get(i);
            double dx = f.at()[0] + 0.5 - px;
            double dz = f.at()[2] + 0.5 - pz;
            int dist = (int) Math.round(Math.sqrt(dx * dx + dz * dz));
            float off = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-dx, dz)) - lookYaw) / 80.0f;
            float edge = Math.clamp(off, -1.0f, 1.0f);
            float x = bend(cx, half, edge);
            float fy = y + edge * edge * 6 + 3;
            float focus = Motion.clamp01(1 - Math.abs(off) * 5);
            float hop = (float) Math.abs(Math.sin(Motion.time() * 2.2f + i)) * 1.6f * Motion.idle();
            Mesh q = Mesh.ink();
            q.quad(x, fy - hop, x - 2.6f, fy + 3.4f - hop, x, fy + 6.8f - hop, x + 2.6f, fy + 3.4f - hop, f.color());
            if (f.locked()) {
                q.arc(x, fy + 3.4f - hop, 4.6f, 5.3f, 0, 6.2832f, f.color());
            }
            q.glow(x, fy + 3.4f, 8, Slab.alpha(f.color(), 0.35f));
            q.draw(g);
            String text = dist >= 10000 ? dist / 1000 + " km" : dist + " m";
            float ta = Math.abs(off) > 1 ? 0.55f : 0.8f;
            Type.draw(g, focus > 0.5f ? f.name() + "  " + text : text, x, fy + 9, 0.72f + focus * 0.18f, Slab.alpha(f.color(), ta + focus * 0.2f), 0.5f);
        }
        waypoints(g, p, cx, half, y, partial);
        g.pose().popMatrix();
    }

    private static float bend(float cx, float half, float off) {
        return cx + (float) Math.sin(off * 1.35f) / 0.976f * half;
    }

    private static void waypoints(GuiGraphicsExtractor g, LocalPlayer p, float cx, float half, float y, float partial) {
        if (!p.connection.getWaypointManager().hasWaypoints() || MC.getCameraEntity() == null) {
            return;
        }
        Level level = MC.level;
        p.connection.getWaypointManager().forEachWaypoint(p, w -> {
            if (w.id().left().map(u -> u.equals(p.getUUID())).orElse(false)) {
                return;
            }
            double angle = w.yawAngleToCamera(level, MC.gameRenderer.mainCamera(), e -> partial);
            float off = Math.clamp((float) angle / 80.0f, -1.0f, 1.0f);
            int color = w.icon().color.orElseGet(() -> 0xFF000000 | w.id().map(Object::hashCode, Object::hashCode) & 0xFFFFFF | 0x404040);
            float x = bend(cx, half, off);
            float wy = y + off * off * 6 - 1;
            Mesh m = Mesh.ink();
            m.rect(x - 2.6f, wy - 2.6f, x + 2.6f, wy + 2.6f, 0xD0000000);
            m.rect(x - 1.8f, wy - 1.8f, x + 1.8f, wy + 1.8f, 0xFF000000 | color);
            m.draw(g);
        });
    }

    // ---- where and when ------------------------------------------------------------------------------------------------

    private static final String[] INFO = {"", "", ""};
    private static long infoTick = -1;
    private static boolean night;
    private static final Motion.Spring CORNER = new Motion.Spring(1, 200, 26);
    private static final Motion.Spring SKY = new Motion.Spring(0, 60, 14);

    public static void info(GuiGraphicsExtractor g) {
        LocalPlayer p = MC.player;
        boolean made = p == null || MC.level == null;
        if (made && !Layout.editing || MC.debugEntries.isOverlayVisible() && !Layout.editing || !Atlas.Set.INFO.on()) {
            return;
        }
        if (made) {
            infoTick = -1;
            night = false;
            INFO[0] = "128  71  -304";
            INFO[1] = "09:00";
            INFO[2] = AtlasLang.t("Geceye ") + "8:20";
        } else if (p.tickCount / 4 != infoTick) {
            infoTick = p.tickCount / 4;
            long time = Math.floorMod(MC.level.getOverworldClockTime(), 24000L);
            int minutes = (int) ((time + 6000) % 24000 * 60 / 1000);
            night = time >= 13000 && time < 23000;
            long s = (night ? 23000 - time : Math.floorMod(13000 - time, 24000L)) / 20;
            INFO[0] = p.getBlockX() + "  " + p.getBlockY() + "  " + p.getBlockZ();
            INFO[1] = pad(minutes / 60) + ":" + pad(minutes % 60);
            INFO[2] = AtlasLang.t(night ? "Sabaha " : "Geceye ") + s / 60 + ":" + pad((int) (s % 60));
        }
        float n = SKY.to(night ? 1 : 0);
        // full screens have the top corner to themselves
        float away = 1 - Motion.clamp01(CORNER.to(MC.gui.screen() == null || MC.gui.screen() instanceof HudEditor || MC.gui.screen().isInGameUi() ? 1 : 0));
        if (away > 0.98f) {
            return;
        }
        Layout.push(g, Layout.Part.INFO, 0, 6, 112, 26);
        if (Layout.Part.INFO.moved()) {
            g.pose().translate(56, 19);
            g.pose().scale(1 - away, 1 - away);
            g.pose().translate(-56, -19);
        } else {
            g.pose().translate(0, -40 * away);
        }
        Mesh m = Mesh.ink();
        m.across(0, 6, 112, 32, 0x78000000, 0);
        m.glow(15, 19, 17, Slab.mix(0x70FFC040, 0x506080FF, Motion.clamp01(n)));
        m.draw(g);
        Mats mat = night ? Mats.QUARTZ : Mats.GLOW;
        Slab.cube(g, mat, mat, 15, 19, 11, 0.785f + n * 3.1416f + Motion.time() * 0.2f * Motion.idle(), 0.5f, 1.15f, 1);
        Type.heavy(g, INFO[1], 29, 9, 1.2f, Paints.TEXT);
        Type.draw(g, INFO[2], 31 + Type.heavyWidth(INFO[1], 1.2f) + 3, 11, 0.75f, Paints.SOFT);
        Type.draw(g, INFO[0], 29, 21, 0.9f, 0xFFD8DBE6);
        g.pose().popMatrix();
    }

    private static String pad(int v) {
        return v < 10 ? "0" + v : String.valueOf(v);
    }

    // ---- effects -------------------------------------------------------------------------------------------------------

    private static final Map<Object, float[]> EFFECT = new java.util.HashMap<>();

    private static List<MobEffectInstance> SOME;

    public static void effects(GuiGraphicsExtractor g) {
        if (MC.player == null && !Layout.editing) {
            return;
        }
        if (Layout.editing && SOME == null) {
            SOME = List.of(new MobEffectInstance(MobEffects.SPEED, 1800, 1), new MobEffectInstance(MobEffects.REGENERATION, 900), new MobEffectInstance(MobEffects.POISON, 500));
        }
        Collection<MobEffectInstance> list = Layout.editing ? SOME : MC.player.getActiveEffects();
        if (list.isEmpty()) {
            EFFECT.clear();
            return;
        }
        int n = 0;
        int seen = 0;
        for (MobEffectInstance e : list) {
            seen += e.showIcon() ? 1 : 0;
        }
        float right = g.guiWidth() - 6;
        Layout.push(g, Layout.Part.EFFECTS, right - 48, 8, 50, Math.max(1, seen) * 23 - 1);
        for (MobEffectInstance e : list) {
            if (!e.showIcon()) {
                continue;
            }
            float[] s = EFFECT.computeIfAbsent(e.getEffect(), k -> new float[]{Motion.time(), 1, n0(g)});
            s[1] = Math.max(s[1], e.getDuration());
            float in = Motion.reduced() ? 1 : Motion.outBack((Motion.time() - s[0]) / 0.4f);
            float y = 8 + n * 23;
            s[2] = Motion.ease(s[2], y, 12);
            y = s[2];
            float x = right - 20 + (1 - in) * 50;
            boolean good = e.getEffect().value().isBeneficial();
            int tone = good ? 0xFF7CF0B0 : 0xFFFF7A6A;
            boolean ending = e.endsWithin(200);
            float a = ending ? 0.6f + 0.4f * (float) Math.sin(Motion.time() * 10) : 1;
            Slab.draw(g, Mats.PANEL, x, y, 20, 20, 7, 0.5f, 1, 1);
            float left = e.isInfiniteDuration() ? 1 : Motion.clamp01(e.getDuration() / s[1]);
            Mesh m = Mesh.ink();
            m.rect(x + 1, y + 1, x + 19, y + 19, 0x90080A10);
            m.gradient(x + 1, y + 1 + 18 * (1 - left), x + 19, y + 19, Slab.alpha(tone, 0.42f), Slab.alpha(tone, 0.12f));
            m.rect(x + 1, y + 0.6f + 18 * (1 - left), x + 19, y + 1.4f + 18 * (1 - left), tone);
            m.draw(g);
            g.blitSprite(RenderPipelines.GUI_TEXTURED, net.minecraft.client.gui.Hud.getMobEffectSprite(e.getEffect()), (int) x + 1, (int) y + 1, 18, 18,
                    Slab.alpha(-1, a));
            int sec = e.getDuration() / 20;
            String t = e.isInfiniteDuration() ? "∞" : sec >= 3600 ? sec / 3600 + "h" : sec / 60 + ":" + pad(sec % 60);
            Type.draw(g, t, x - 4, y + 4 - (e.getAmplifier() > 0 ? 4 : 0), 0.95f, Paints.TEXT, 1);
            if (e.getAmplifier() > 0) {
                Type.draw(g, roman(e.getAmplifier() + 1), x - 4, y + 11, 0.8f, tone, 1);
            }
            n++;
        }
        g.pose().popMatrix();
    }

    private static float n0(GuiGraphicsExtractor g) {
        return 8;
    }

    private static final String[] ROMAN = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

    private static String roman(int n) {
        return n < ROMAN.length ? ROMAN[n] : String.valueOf(n);
    }

    // ---- durability ------------------------------------------------------------------------------------------------------

    public static void durability(GuiGraphicsExtractor g) {
        Player p = player();
        if (p == null || RISE.value < 0.5f) {
            return;
        }
        ItemStack s = p.getMainHandItem();
        if (!s.isDamageableItem()) {
            return;
        }
        int left = s.getMaxDamage() - s.getDamageValue();
        float share = left / (float) s.getMaxDamage();
        int color = share < 0.5f ? Slab.mix(0xFFFF4A3A, 0xFFFFD24A, share * 2) : Slab.mix(0xFFFFD24A, 0xFF8CFF7A, share * 2 - 1);
        float v = SLOT[Math.max(0, slotNow)].value;
        open(g, Layout.Part.BELT, beltLeft, beltTop - 18, beltRight - beltLeft, 42);
        Type.draw(g, String.valueOf(left), X[Math.max(0, slotNow)] + 1 + (17 + v * 10) * 0.5f, beltTop - 17 - v, 0.8f, color, 0.5f);
        g.pose().popMatrix();
    }

    // ---- bosses --------------------------------------------------------------------------------------------------------

    private static final Map<Object, Object[]> BOSS = new java.util.HashMap<>();

    public static void bosses(GuiGraphicsExtractor g, Map<?, LerpingBossEvent> events) {
        if (events.isEmpty()) {
            BOSS.clear();
            return;
        }
        float y = horizonEnd + 6;
        float w = Math.min(230, g.guiWidth() * 0.46f);
        float cx = g.guiWidth() * 0.5f;
        int rows = Math.min(events.size(), Math.max(1, (int) Math.ceil((g.guiHeight() / 3.0f + 20 - y) / 30)));
        Layout.push(g, Layout.Part.BOSS, cx - w * 0.5f - 9, y - 4, w + 18, 28 + (rows - 1) * 30);
        for (LerpingBossEvent e : events.values()) {
            Object[] s = BOSS.computeIfAbsent(e.getId(), k -> new Object[]{Motion.time(), new Channel()});
            float in = Motion.reduced() ? 1 : Motion.outBack((Motion.time() - (Float) s[0]) / 0.5f);
            Channel c = (Channel) s[1];
            float ww = w * in;
            float x = cx - ww * 0.5f;
            int color = switch (e.getColor()) {
                case PINK -> 0xFFFF77C8;
                case BLUE -> 0xFF4FA8FF;
                case RED -> 0xFFF0353F;
                case GREEN -> 0xFF5AE06A;
                case YELLOW -> 0xFFFFD84A;
                case PURPLE -> 0xFFB06BFF;
                default -> 0xFFE8ECF5;
            };
            Slab.draw(g, Mats.BRICKS, x - 8, y + 8, ww + 16, 14, 5, 0.6f, 1, 1);
            c.draw(g, x, y + 12, ww, 6, e.getProgress(), e.getProgress() * 100, color, false, 0);
            int notches = switch (e.getOverlay()) {
                case NOTCHED_6 -> 6;
                case NOTCHED_10 -> 10;
                case NOTCHED_12 -> 12;
                case NOTCHED_20 -> 20;
                default -> 0;
            };
            Mesh m = Mesh.ink();
            for (int i = 1; i < notches; i++) {
                m.rect(x + ww * i / notches - 0.6f, y + 12, x + ww * i / notches + 0.6f, y + 18, 0xC0101218);
            }
            m.draw(g);
            FormattedCharSequence name = e.getName().getVisualOrderText();
            g.text(MC.font, name, (int) (cx - MC.font.width(name) * 0.5f), (int) y - 2, -1, true);
            y += 30;
            if (y > g.guiHeight() / 3.0f + 20) {
                break;
            }
        }
        g.pose().popMatrix();
    }

    // ---- words ---------------------------------------------------------------------------------------------------------

    private static Component said;
    private static float saidAt;

    public static void message(GuiGraphicsExtractor g, Component text, float time, boolean rainbow) {
        if (text == null || time <= 0) {
            said = null;
            return;
        }
        if (said == null || !said.equals(text)) {
            if (said == null) {
                saidAt = Motion.time();
            }
            said = text;
        }
        float in = Motion.reduced() ? 1 : Motion.outBack((Motion.time() - saidAt) / 0.3f);
        float a = Motion.clamp01(time / 12.0f);
        int w = MC.font.width(text);
        int color = rainbow ? 0xFF000000 | Mth.hsvToRgb((Motion.time() * 0.4f) % 1, 0.6f, 1) : -1;
        Layout.push(g, Layout.Part.MESSAGE, (g.guiWidth() - w) * 0.5f - 8, above(g) - 31, w + 16, 16);
        g.pose().translate(g.guiWidth() * 0.5f, above(g) - 27);
        g.pose().scale(Math.clamp(in, 0.1f, 1.15f), 1);
        Slab.draw(g, Mats.PANEL, -w * 0.5f - 8, -4, w + 16, 16, 10, 0.45f, 1, a);
        g.text(MC.font, text, -w / 2, 0, Slab.alpha(color, a), true);
        g.pose().popMatrix();
    }

    private static Component titled;
    private static float titledAt;

    public static void title(GuiGraphicsExtractor g, Component title, Component sub, float alpha) {
        if (title == null || alpha <= 0.01f) {
            titled = null;
            return;
        }
        if (titled != title) {
            titled = title;
            titledAt = Motion.time();
        }
        float age = Motion.reduced() ? 9 : Motion.time() - titledAt;
        int w = MC.font.width(title);
        float s = Math.min(4, g.guiWidth() * 0.86f / Math.max(1, w));
        float in = Motion.outCubic(age / 0.45f);
        Layout.push(g, Layout.Part.TITLE, (g.guiWidth() - w * s) * 0.5f, g.guiHeight() * 0.5f - 50, w * s, 9 * s + (sub == null ? 10 : 33));
        g.pose().translate(g.guiWidth() * 0.5f, g.guiHeight() * 0.5f - 46 - (1 - in) * 26);
        Mesh m = Mesh.ink();
        float bw = (w * s * 0.5f + 60) * in;
        m.across(-bw, -4, 0, 9 * s + 4, 0, Slab.alpha(0x80060810, alpha));
        m.across(0, -4, bw, 9 * s + 4, Slab.alpha(0x80060810, alpha), 0);
        m.rect(-bw * 0.6f, 9 * s + 4, bw * 0.6f, 9 * s + 5.5f, Slab.alpha(Paints.WARM, alpha * in));
        m.draw(g);
        g.pose().pushMatrix();
        g.pose().scale(s * (0.9f + 0.1f * in), s * (0.9f + 0.1f * in));
        g.text(MC.font, title, -w / 2, 1, Slab.alpha(-1, alpha * in), true);
        g.pose().popMatrix();
        if (sub != null) {
            float t = Motion.outCubic((age - 0.15f) / 0.4f);
            int sw = MC.font.width(sub);
            float ss = Math.min(2, g.guiWidth() * 0.86f / Math.max(1, sw));
            g.pose().translate(0, 9 * s + 11 + (1 - t) * 10);
            g.pose().scale(ss, ss);
            g.text(MC.font, sub, -sw / 2, 0, Slab.alpha(-1, alpha * t), true);
        }
        g.pose().popMatrix();
    }

    // ---- made up contents, for the screen that moves the pieces ------------------------------------------------------------

    private static final Component BIG = Component.literal("Atlas");
    private static Map<Integer, LerpingBossEvent> foe;
    private static net.minecraft.client.gui.components.toasts.SystemToast toast;

    /** Ends with a popMatrix. */
    public static void toasts(GuiGraphicsExtractor g) {
        if (Atlas.off()) {
            g.pose().pushMatrix();
        } else {
            Layout.push(g, Layout.Part.TOAST, g.guiWidth() - 160, 0, 160, 32);
        }
    }

    /** The language may have changed since. */
    static void forget() {
        toast = null;
        Side.made = null;
    }

    static void sample(GuiGraphicsExtractor g) {
        step(g);
        horizon(g, 1);
        info(g);
        if (Atlas.Set.BOSS.on()) {
            if (foe == null) {
                foe = Map.of(0, new LerpingBossEvent(new java.util.UUID(0, 7), Component.translatable("entity.minecraft.ender_dragon"), 0.7f,
                        net.minecraft.world.BossEvent.BossBarColor.PURPLE, net.minecraft.world.BossEvent.BossBarOverlay.NOTCHED_10, false, false, false));
            }
            bosses(g, foe);
        }
        Component sub = Component.literal(AtlasLang.t("Büyük yazı"));
        title(g, BIG, sub, 0.75f);
        if (Atlas.Set.SIDEBAR.on()) {
            Side.sample(g);
        }
        if (Atlas.Set.CHAT.on()) {
            Talk.sample(g);
        }
        if (Atlas.Set.EFFECTS.on()) {
            effects(g);
        }
        g.nextStratum();
        if (Atlas.Set.HOTBAR.on()) {
            belt(g, MC.getDeltaTracker());
            experience(g);
            name(g, Component.translatable("item.minecraft.diamond_sword"), 1, 1);
            message(g, Component.literal(AtlasLang.t("Kısa ileti")), 60, false);
        }
        if (Atlas.Set.VITALS.on()) {
            vitals(g);
        }
        if (toast == null) {
            toast = new net.minecraft.client.gui.components.toasts.SystemToast(net.minecraft.client.gui.components.toasts.SystemToast.SystemToastId.PERIODIC_NOTIFICATION,
                    Component.literal(AtlasLang.t("Bildirimler")), Component.literal("Atlas"));
        }
        toasts(g);
        g.pose().translate(g.guiWidth() - 160, 0);
        Sprites.toast = true;
        toast.extractRenderState(g, MC.font, 1000);
        Sprites.toast = false;
        g.pose().popMatrix();
    }
}
