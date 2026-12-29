package atlas;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Containers as objects: the block that was opened stands in front of you in its own material with a lid that swings
 * up, your pack hangs under it as a second piece and your belt as a third. Items hop into place, lift under the
 * pointer and fly from slot to slot.
 */
public final class Packs {
    /** What a screen remembers between frames. */
    public static final class State {
        final float born = Motion.time();
        float[] lift = new float[0];
        float[] pop = new float[0];
        ItemStack[] had = new ItemStack[0];
        final List<Flying> air = new ArrayList<>();
        float carryX;
        float carryY;
        float carryTilt;
        boolean carrying;
        long frame;
        int over = -1;
        AbstractContainerMenu menu;
        /** The block this was opened from, if it is known. */
        Block block;
        boolean asked;
    }

    private static final class Flying {
        ItemStack stack;
        float fx;
        float fy;
        int to;
        float at;
    }

    /** Implemented by every container screen. */
    public interface Has {
        State atlas$pack();

        int atlas$left();

        int atlas$top();

        int atlas$wide();

        int atlas$tall();

        Slot atlas$over();

        void atlas$labels(int titleX, int titleY, int packX, int packY);
    }

    private static final Map<Slot, int[]> HOME = new WeakHashMap<>();

    private Packs() {
    }

    // ---- where slots are ---------------------------------------------------------------------------------------------

    private static boolean belt(Slot s) {
        return s.container instanceof Inventory && s.getContainerSlot() < 9;
    }

    private static boolean pack(Slot s) {
        return s.container instanceof Inventory && s.getContainerSlot() >= 9 && s.getContainerSlot() < 36;
    }

    public static boolean ownBody() {
        return Atlas.Set.CAMERA.on() && !Motion.reduced();
    }

    /** Pulls your pack and your belt away from the block. Positions are always set from the original ones. */
    public static void arrange(AbstractContainerScreen<?> screen) {
        if (screen instanceof CreativeModeInventoryScreen) {
            return;
        }
        boolean on = !Atlas.off();
        boolean me = screen instanceof InventoryScreen;
        int packY = Integer.MAX_VALUE;
        int i = 0;
        for (Slot s : screen.getMenu().slots) {
            int[] h = HOME.computeIfAbsent(s, k -> new int[]{k.x, k.y});
            s.x = h[0];
            s.y = h[1];
            if (on) {
                if (belt(s)) {
                    s.y += 13;
                } else if (pack(s)) {
                    s.y += 9;
                    packY = Math.min(packY, s.y);
                } else if (me && ownBody()) {
                    if (i == 0) {
                        s.x = 130;
                        s.y = 32;
                    } else if (i < 5) {
                        s.x = 48 + (i - 1) % 2 * 20;
                        s.y = 22 + (i - 1) / 2 * 20;
                    } else if (i < 9) {
                        s.x = -30;
                        s.y = 2 + (i - 5) * 24;
                    } else {
                        s.x = -30;
                        s.y = 2 + 4 * 24;
                    }
                }
            }
            i++;
        }
        if (on && screen instanceof Has h && packY != Integer.MAX_VALUE) {
            h.atlas$labels(me && ownBody() ? 26 : Integer.MIN_VALUE, 5, Integer.MIN_VALUE, packY - 11);
        }
    }

    // ---- the objects -------------------------------------------------------------------------------------------------

    private static Block used;
    private static long usedAt;

    public static void used(Block block) {
        used = block;
        usedAt = System.nanoTime();
    }

    /** All chests open the same screen; the block that was clicked tells which one it is. Null for carts, boats and menus of servers. */
    private static Block block(AbstractContainerScreen<?> s) {
        State st = ((Has) s).atlas$pack();
        if (!st.asked) {
            st.asked = true;
            Block b = System.nanoTime() - usedAt < 3_000_000_000L ? used : null;
            used = null;
            boolean fits = s instanceof ShulkerBoxScreen ? b instanceof ShulkerBoxBlock
                    : s instanceof ContainerScreen && (title(s).contains("ender") ? b instanceof EnderChestBlock : b instanceof ChestBlock || b instanceof BarrelBlock);
            st.block = fits ? b : null;
        }
        return st.block;
    }

    private static String title(AbstractContainerScreen<?> s) {
        return s.getTitle().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents c ? c.getKey() : "";
    }

    private static final Map<Block, Mats[]> OPENED = new java.util.HashMap<>();

    private static Mats[] look(Block block) {
        return OPENED.computeIfAbsent(block, b -> {
            String n = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(b).getPath();
            Mats m = null;
            if (b instanceof ShulkerBoxBlock) {
                m = Mats.PURPUR;
                for (Mats x : Mats.values()) {
                    if (x.id.getPath().equals("block/" + n)) {
                        m = x;
                    }
                }
            } else if (n.contains("copper")) {
                m = n.contains("oxidized") ? Mats.OXIDE : n.contains("weathered") ? Mats.COPPER2 : n.contains("exposed") ? Mats.COPPER1 : Mats.COPPER;
            } else if (n.contains("trapped")) {
                m = Mats.TRAPPED;
            } else if (b instanceof BarrelBlock) {
                return new Mats[]{Mats.SPRUCE, Mats.BARREL_TOP, Mats.BARREL};
            } else if (b instanceof EnderChestBlock) {
                m = Mats.OBSIDIAN;
            }
            return m == null ? new Mats[]{Mats.PLANKS, Mats.CHEST, Mats.CHEST} : new Mats[]{m, m, m};
        });
    }

    private static final Map<Class<?>, Mats[]> LOOK = new WeakHashMap<>();

    /** Panel material, then lid and side of the block that stands for it. */
    private static Mats[] look(AbstractContainerScreen<?> s) {
        Block b = block(s);
        if (b != null) {
            return look(b);
        }
        if (s instanceof ContainerScreen) {
            String t = s.getTitle().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents c ? c.getKey() : "";
            if (t.contains("ender")) {
                return new Mats[]{Mats.OBSIDIAN, Mats.OBSIDIAN, Mats.OBSIDIAN};
            }
            if (t.contains("barrel")) {
                return new Mats[]{Mats.SPRUCE, Mats.BARREL_TOP, Mats.BARREL};
            }
            return new Mats[]{Mats.PLANKS, Mats.CHEST, Mats.CHEST};
        }
        return LOOK.computeIfAbsent(s.getClass(), k -> {
            String n = k.getSimpleName();
            Mats[] m = n.startsWith("Inventory") || n.startsWith("Creative") ? new Mats[]{Mats.PANEL, Mats.CRAFT_TOP, Mats.CRAFT}
                    : n.startsWith("Crafting") ? new Mats[]{Mats.PLANKS, Mats.CRAFT_TOP, Mats.CRAFT}
                    : n.startsWith("Blast") ? new Mats[]{Mats.STONE, Mats.FURNACE_TOP, Mats.FURNACE}
                    : n.startsWith("Smoker") ? new Mats[]{Mats.SPRUCE, Mats.FURNACE_TOP, Mats.FURNACE}
                    : n.startsWith("Furnace") ? new Mats[]{Mats.STONE, Mats.FURNACE_TOP, Mats.FURNACE}
                    : n.startsWith("Shulker") ? new Mats[]{Mats.PURPUR, Mats.PURPUR, Mats.PURPUR}
                    : n.startsWith("Anvil") ? new Mats[]{Mats.BASALT, Mats.NETHERITE, Mats.NETHERITE}
                    : n.startsWith("Smithing") ? new Mats[]{Mats.BASALT, Mats.NETHERITE, Mats.NETHERITE}
                    : n.startsWith("Enchant") ? new Mats[]{Mats.OBSIDIAN, Mats.BOOKS, Mats.BOOKS}
                    : n.startsWith("Beacon") ? new Mats[]{Mats.BLUE_ICE, Mats.DIAMOND, Mats.DIAMOND}
                    : n.startsWith("Brewing") ? new Mats[]{Mats.DARK, Mats.MAGMA, Mats.MAGMA}
                    : n.startsWith("Loom") ? new Mats[]{Mats.PLANKS, Mats.LOOM_TOP, Mats.LOOM}
                    : n.startsWith("Cartography") ? new Mats[]{Mats.SPRUCE, Mats.CARTOGRAPHY_TOP, Mats.CARTOGRAPHY}
                    : n.startsWith("Merchant") ? new Mats[]{Mats.PLANKS, Mats.EMERALD, Mats.EMERALD}
                    : n.startsWith("Horse") || n.startsWith("Naut") ? new Mats[]{Mats.OAK, Mats.HAY_TOP, Mats.HAY}
                    : n.startsWith("Crafter") ? new Mats[]{Mats.COPPER, Mats.CRAFT_TOP, Mats.CRAFT}
                    : n.startsWith("Stonecutter") || n.startsWith("Grind") ? new Mats[]{Mats.STONE, Mats.IRON, Mats.IRON}
                    : new Mats[]{Mats.STONE, Mats.IRON, Mats.IRON};
            return m;
        });
    }

    /** The block that was opened, as itself. */
    private static ItemStack emblem(AbstractContainerScreen<?> s) {
        Block b = block(s);
        if (b != null) {
            return EMBLEM.computeIfAbsent(b.toString(), n -> new ItemStack(b));
        }
        String key = s.getClass().getSimpleName();
        if (s instanceof ContainerScreen || key.startsWith("Dispenser")) {
            key += s.getTitle().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents c ? c.getKey() : "";
        }
        return EMBLEM.computeIfAbsent(key, n -> {
            var it = n.contains("ender") ? net.minecraft.world.item.Items.ENDER_CHEST : n.contains("barrel") ? net.minecraft.world.item.Items.BARREL
                    : n.contains("dropper") ? net.minecraft.world.item.Items.DROPPER : n.startsWith("Dispenser") ? net.minecraft.world.item.Items.DISPENSER
                    : n.startsWith("Container") ? net.minecraft.world.item.Items.CHEST
                    : n.startsWith("Blast") ? net.minecraft.world.item.Items.BLAST_FURNACE : n.startsWith("Smoker") ? net.minecraft.world.item.Items.SMOKER
                    : n.startsWith("Furnace") ? net.minecraft.world.item.Items.FURNACE : n.startsWith("Shulker") ? net.minecraft.world.item.Items.SHULKER_BOX
                    : n.startsWith("Anvil") ? net.minecraft.world.item.Items.ANVIL : n.startsWith("Smithing") ? net.minecraft.world.item.Items.SMITHING_TABLE
                    : n.startsWith("Enchant") ? net.minecraft.world.item.Items.ENCHANTING_TABLE : n.startsWith("Beacon") ? net.minecraft.world.item.Items.BEACON
                    : n.startsWith("Brewing") ? net.minecraft.world.item.Items.BREWING_STAND : n.startsWith("Loom") ? net.minecraft.world.item.Items.LOOM
                    : n.startsWith("Cartography") ? net.minecraft.world.item.Items.CARTOGRAPHY_TABLE : n.startsWith("Merchant") ? net.minecraft.world.item.Items.EMERALD
                    : n.startsWith("Horse") ? net.minecraft.world.item.Items.SADDLE : n.startsWith("Naut") ? net.minecraft.world.item.Items.NAUTILUS_SHELL
                    : n.startsWith("Crafter") ? net.minecraft.world.item.Items.CRAFTER : n.startsWith("Stonecutter") ? net.minecraft.world.item.Items.STONECUTTER
                    : n.startsWith("Grind") ? net.minecraft.world.item.Items.GRINDSTONE : n.startsWith("Hopper") ? net.minecraft.world.item.Items.HOPPER
                    : n.startsWith("Crafting") || n.startsWith("Inventory") ? net.minecraft.world.item.Items.CRAFTING_TABLE : net.minecraft.world.item.Items.CHEST;
            return new ItemStack(it);
        });
    }

    private static final Map<String, ItemStack> EMBLEM = new java.util.HashMap<>();

    private static float bodyEnd(AbstractContainerScreen<?> s, Has h) {
        float end = h.atlas$tall();
        if (s instanceof CreativeModeInventoryScreen) {
            return end;
        }
        for (Slot t : s.getMenu().slots) {
            if (pack(t)) {
                end = Math.min(end, t.y - 16);
            }
        }
        return end;
    }

    /** One box: a clear stone frame, a light floor that dark things stand out against, and a warm rim under the pointer. */
    static void well(Mesh m, float x, float y, float size, float lit, boolean gold) {
        float x1 = x + size;
        float y1 = y + size;
        m.rect(x - 1, y - 1, x1 + 1, y1 + 1, 0xFF06070B);
        int top = Slab.mix(gold ? 0xFF8A6E34 : 0xFF3A4150, Paints.WARM, lit);
        int low = Slab.mix(gold ? 0xFFE2B75A : 0xFFA3AFC4, 0xFFFFE9B8, lit);
        m.rect(x - 0.34f, y - 0.34f, x1 + 0.34f, y1 + 0.34f, top);
        m.rect(x - 0.34f, y1 - 0.67f, x1 + 0.34f, y1 + 0.34f, low);
        m.rect(x1 - 0.67f, y - 0.34f, x1 + 0.34f, y1 + 0.34f, low);
        m.gradient(x + 0.67f, y + 0.67f, x1 - 0.67f, y1 - 0.67f, Slab.mix(0xFF49526A, 0xFF8A6A38, lit), Slab.mix(0xFF717E98, 0xFFD09A48, lit));
        m.gradient(x + 0.67f, y + 0.67f, x1 - 0.67f, y + 3, 0x58000000, 0);
        if (lit > 0.02f) {
            m.glow(x + size * 0.5f, y + size * 0.5f, size * 0.95f, Slab.alpha(0xFFFFC65A, 0.45f * lit));
        }
    }

    private static void recess(Mesh m, float x, float y, float w, float h) {
        m.rect(x - 1, y - 1, x + w + 1, y + h + 1, 0xC0050609);
        m.gradient(x, y, x + w, y + h, 0xD80A0C12, 0xD81A1D27);
        m.gradient(x, y, x + w, y + 5, 0x90000000, 0);
    }

    /** Drawn where the game would paint its grey sheet. */
    static void body(GuiGraphicsExtractor g, AbstractContainerScreen<?> screen, float x0, float y0, float x1, float y1) {
        if (!(screen instanceof Has h)) {
            return;
        }
        State st = h.atlas$pack();
        long f = Motion.frameId();
        if (st.frame == f) {
            return; // chests paint their sheet in two halves
        }
        st.frame = f;
        float age = Motion.reduced() ? 9 : Motion.time() - st.born;
        float x = h.atlas$left();
        float y = h.atlas$top();
        float w = h.atlas$wide();
        float end = bodyEnd(screen, h);
        Mats[] mats = look(screen);
        float b = Motion.clamp01(age / 0.30f);
        boolean creative = screen instanceof CreativeModeInventoryScreen;
        boolean me = screen instanceof InventoryScreen;
        // the block
        Slab.draw(g, mats[0], x - 5, y - 5, w + 10, end + 5, 24, 0.62f, b, 1);
        Mesh m = Mesh.ink();
        m.gradient(x - 2, y - 2, x + w + 2, y + end - 3, 0x9A0A0C12, 0x700A0C12);
        m.draw(g);
        float packTop = 9999;
        float beltTop = 9999;
        for (Slot t : screen.getMenu().slots) {
            if (pack(t)) {
                packTop = Math.min(packTop, t.y);
            } else if (belt(t)) {
                beltTop = Math.min(beltTop, t.y);
            }
        }
        if (!creative) {
            float late = Motion.clamp01((age - 0.06f) / 0.30f);
            float drop = (1 - Motion.outBack(late)) * 40;
            float cx = x + (packTop < 9999 ? packLeft(screen) - 5 : 0);
            if (packTop < 9999) {
                Slab.draw(g, Mats.PANEL, cx, y + packTop - 14 + drop, 172, 69, 16, 0.58f, late, 1);
                for (int i = 0; i < 2 && late > 0.9f; i++) { // straps down to the belt
                    Slab.draw(g, Mats.OAK, cx + 22 + i * 120, y + packTop + 52, 8, beltTop - packTop - 50, 5, 0.5f, 1, 1);
                }
            }
            if (beltTop < 9999) {
                float late2 = Motion.clamp01((age - 0.12f) / 0.30f);
                float drop2 = (1 - Motion.outBack(late2)) * 50;
                Slab.draw(g, Mats.TILES, cx - 3, y + beltTop - 4 + drop2, 178, 24, 18, 0.78f, late2, 1);
            }
        }
        if (me && ownBody()) {
            float late = Motion.outBack((age - 0.1f) / 0.35f);
            Slab.draw(g, Mats.TILES, x - 35 - (1 - late) * 40, y - 4, 26, 24 * 5 + 6, 14, 0.7f, Motion.clamp01(late), 1);
        }
        // wells
        Mesh q = Mesh.ink();
        AbstractContainerMenu menu = screen.getMenu();
        ensure(st, menu);
        for (int i = 0; i < menu.slots.size(); i++) {
            Slot s = menu.slots.get(i);
            if (!s.isActive()) {
                continue;
            }
            float in = wave(age, s);
            if (in <= 0.01f) {
                continue;
            }
            boolean out = !creative && !(s.container instanceof Inventory) && !s.mayPlace(Items.ANY) && s.getClass() != Slot.class;
            float size = 16 * Math.min(1.1f, in);
            float o = 8 - size * 0.5f;
            if (out) {
                q.glow(x + s.x + 8, y + s.y + 8, 24, 0x30FFC65A);
                size += 6;
                o -= 3;
            }
            well(q, x + s.x + o, y + s.y + o, size, st.lift[i], out || belt(s) && i == -1);
        }
        if (screen instanceof atlas.mixin.BinSlotAccessor c) { // the slot that destroys what is put into it
            Slot bin = c.atlas$bin();
            int i = bin == null ? -1 : menu.slots.indexOf(bin);
            if (i >= 0 && bin.isActive()) {
                float in = wave(age, bin);
                Icons.bin(q, x + bin.x + 8, y + bin.y + 8, 15 * Math.min(1.1f, in) + st.lift[i], Motion.clamp01(st.lift[i]), in);
            }
        }
        parts(g, q, screen, x, y);
        q.draw(g);
        extras(g, screen, x, y);
        // the block itself, standing on the corner
        float hop = Motion.outBack((age - 0.15f) / 0.4f);
        float size = 21 * hop;
        if (!creative && size > 0.5f) {
            float t = Motion.wave();
            float k = size / 16 * 1.12f;
            g.pose().pushMatrix();
            g.pose().translate(x + 3, y + 1 - (float) Math.sin(t * 1.6f) * 1.2f * Motion.idle());
            g.pose().rotate((1 - Motion.clamp01(hop)) * 2 + (float) Math.sin(t * 0.8f) * 0.05f * Motion.idle());
            g.pose().scale(k, k);
            g.pose().translate(-8, -8);
            g.item(emblem(screen), 0, 0);
            g.pose().popMatrix();
        }
    }

    private static float packLeft(AbstractContainerScreen<?> s) {
        for (Slot t : s.getMenu().slots) {
            if (pack(t)) {
                return t.x;
            }
        }
        return 8;
    }

    /** Something no slot of the game's own accepts, to tell a result from an input. */
    private static final class Items {
        static final ItemStack ANY = new ItemStack(net.minecraft.world.item.Items.STICK);
    }

    private static float wave(float age, Slot s) {
        if (Motion.reduced()) {
            return 1;
        }
        return Motion.outBack((age - 0.10f - (s.x + s.y * 1.3f) * 0.0006f) / 0.22f);
    }

    /** Hollows that are part of the block's shape. */
    private static void parts(GuiGraphicsExtractor g, Mesh m, AbstractContainerScreen<?> s, float x, float y) {
        switch (s.getClass().getSimpleName()) {
            case "InventoryScreen" -> {
                if (!ownBody()) {
                    recess(m, x + 26, y + 8, 49, 70);
                }
            }
            case "HorseInventoryScreen", "NautilusInventoryScreen" -> recess(m, x + 26, y + 18, 52, 52);
            case "StonecutterScreen" -> {
                recess(m, x + 51, y + 14, 66, 56);
                recess(m, x + 119, y + 14, 12, 56);
            }
            case "LoomScreen" -> {
                recess(m, x + 59, y + 12, 58, 58);
                recess(m, x + 119, y + 12, 12, 58);
                recess(m, x + 140, y + 7, 22, 42);
            }
            case "CartographyTableScreen" -> recess(m, x + 66, y + 12, 68, 68);
            case "MerchantScreen" -> {
                recess(m, x + 4, y + 16, 97, 142);
                m.rect(x + 104, y + 6, x + 105, y + 84, 0x60000000);
            }
            case "BeaconScreen" -> {
                recess(m, x + 10, y + 10, 100, 92);
                recess(m, x + 116, y + 10, 104, 92);
                recess(m, x + 14, y + 106, 112, 22);
            }
            case "SmithingScreen" -> recess(m, x + 121, y + 20, 40, 56);
            case "CreativeModeInventoryScreen" -> {
                if (!((CreativeModeInventoryScreen) s).isInventoryOpen()) { // that tab has the bin there and nothing to scroll
                    recess(m, x + 175, y + 18, 12, 112);
                }
            }
            default -> {
            }
        }
    }

    private static void extras(GuiGraphicsExtractor g, AbstractContainerScreen<?> s, float x, float y) {
        boolean done = false;
        for (Slot t : s.getMenu().slots) {
            if (!(t.container instanceof Inventory) && t.hasItem() && !t.mayPlace(Items.ANY) && t.getClass() != Slot.class) {
                done = true;
                break;
            }
        }
        float on = done ? 1 : 0;
        switch (s.getClass().getSimpleName()) {
            case "InventoryScreen" -> Sprites.arrow(g, x + (ownBody() ? 96 : 134), y + (ownBody() ? 32 : 29), ownBody() ? 24 : 16, 14, on);
            case "CraftingScreen" -> Sprites.arrow(g, x + 88, y + 35, 26, 16, on);
            case "AnvilScreen", "SmithingScreen", "GrindstoneScreen", "CartographyTableScreen", "CrafterScreen" -> {
                float ax = s.getClass().getSimpleName().equals("GrindstoneScreen") ? 94 : s.getClass().getSimpleName().equals("CartographyTableScreen") ? 37
                        : s.getClass().getSimpleName().equals("SmithingScreen") ? 66 : s.getClass().getSimpleName().equals("CrafterScreen") ? 86 : 101;
                float ay = s.getClass().getSimpleName().equals("GrindstoneScreen") ? 34 : s.getClass().getSimpleName().equals("CartographyTableScreen") ? 36 : 48;
                if (s.getClass().getSimpleName().equals("CrafterScreen")) {
                    ay = 26;
                }
                Sprites.arrow(g, x + ax, y + ay, 26, 16, on);
            }
            case "FurnaceScreen", "BlastFurnaceScreen", "SmokerScreen" -> {
                Sprites.flame(g, x + 56, y + 36, 14, 14, 0);
                Sprites.arrow(g, x + 79, y + 34, 24, 16, 0);
            }
            case "MerchantScreen" -> Sprites.arrow(g, x + 186, y + 38, 24, 14, on);
            default -> {
            }
        }
    }

    // ---- items -------------------------------------------------------------------------------------------------------

    private static void ensure(State st, AbstractContainerMenu menu) {
        int n = menu.slots.size();
        if (st.lift.length != n || st.menu != menu) {
            st.lift = new float[n];
            st.pop = new float[n];
            st.had = new ItemStack[n];
            for (int i = 0; i < n; i++) {
                st.had[i] = menu.slots.get(i).getItem().copy();
            }
            st.air.clear();
            st.menu = menu;
        }
    }

    /** Finds out what moved since the last frame and sends it flying. */
    public static void watch(AbstractContainerScreen<?> screen) {
        State st = ((Has) screen).atlas$pack();
        AbstractContainerMenu menu = screen.getMenu();
        ensure(st, menu);
        Slot over = ((Has) screen).atlas$over();
        int now = over == null ? -1 : over.index;
        if (now != st.over) {
            st.over = now;
            if (now >= 0) {
                Sfx.hover();
            }
        }
        boolean creative = screen instanceof CreativeModeInventoryScreen;
        int[] less = null;
        int gone = 0;
        int came = 0;
        for (int i = 0; i < st.had.length && i < menu.slots.size(); i++) {
            Slot s = menu.slots.get(i);
            st.lift[i] = Motion.ease(st.lift[i], s == over ? 1 : 0, 20);
            st.pop[i] = Motion.ease(st.pop[i], 0, 9);
            ItemStack is = s.getItem();
            ItemStack was = st.had[i];
            if (is.getCount() == was.getCount() && ItemStack.isSameItem(is, was)) {
                continue;
            }
            if (!creative && !was.isEmpty() && (is.isEmpty() || is.getCount() < was.getCount())) {
                gone++;
                if (less == null) {
                    less = new int[]{i};
                } else {
                    less = java.util.Arrays.copyOf(less, less.length + 1);
                    less[less.length - 1] = i;
                }
            } else if (!is.isEmpty()) {
                came++;
            }
        }
        if (gone + came == 0) {
            return;
        }
        boolean fly = !creative && less != null && came > 0 && came <= 12 && !Motion.reduced();
        for (int i = 0; i < st.had.length && i < menu.slots.size(); i++) {
            Slot s = menu.slots.get(i);
            ItemStack is = s.getItem();
            ItemStack was = st.had[i];
            if (is.getCount() == was.getCount() && ItemStack.isSameItem(is, was)) {
                continue;
            }
            if (!is.isEmpty() && (was.isEmpty() || is.getCount() > was.getCount() || !ItemStack.isSameItem(is, was))) {
                st.pop[i] = 1;
                if (fly) {
                    for (int from : less) {
                        if (ItemStack.isSameItem(st.had[from], is)) {
                            Slot a = menu.slots.get(from);
                            Flying f = new Flying();
                            f.stack = is.copyWithCount(1);
                            f.fx = a.x;
                            f.fy = a.y;
                            f.to = i;
                            st.air.add(f);
                            st.pop[i] = -1;
                            break;
                        }
                    }
                }
            }
        }
        for (int i = 0; i < st.had.length && i < menu.slots.size(); i++) {
            ItemStack is = menu.slots.get(i).getItem();
            if (is.getCount() != st.had[i].getCount() || !ItemStack.isSameItem(is, st.had[i])) {
                st.had[i] = is.copy();
            }
        }
    }

    /** The pose one slot's item is drawn in. Always followed by a pop. */
    public static void pose(GuiGraphicsExtractor g, AbstractContainerScreen<?> screen, Slot s) {
        g.pose().pushMatrix();
        State st = ((Has) screen).atlas$pack();
        int i = s.index;
        if (Atlas.off() || i < 0 || i >= st.lift.length || screen.getMenu().slots.get(i) != s) {
            return;
        }
        float in = wave(Motion.time() - st.born, s);
        float lift = st.lift[i];
        float pop = st.pop[i];
        boolean waits = false;
        for (Flying f : st.air) {
            waits |= f.to == i;
        }
        float k = Math.max(0.001f, in) * (1 + lift * 0.18f + (pop > 0 ? pop * 0.3f : 0)) * (waits ? 0.55f : 1);
        float tilt = lift > 0.02f ? (float) Math.sin(Motion.wave() * 5) * 0.06f * lift * Motion.idle() : 0;
        g.pose().translate(s.x + 8, s.y + 8 - lift * 2 - Math.max(0, pop) * 3);
        g.pose().rotate(tilt);
        g.pose().scale(k, k);
        g.pose().translate(-s.x - 8, -s.y - 8);
    }

    /** What is in the air, over everything in the block; in the block's own space. */
    public static void flying(GuiGraphicsExtractor g, AbstractContainerScreen<?> screen) {
        State st = ((Has) screen).atlas$pack();
        for (int i = st.air.size() - 1; i >= 0; i--) {
            Flying f = st.air.get(i);
            f.at += Motion.dt() / 0.17f;
            if (f.at >= 1 || f.to >= screen.getMenu().slots.size()) {
                st.air.remove(i);
                if (f.to < st.pop.length) {
                    st.pop[f.to] = 0.8f;
                }
                continue;
            }
            Slot to = screen.getMenu().slots.get(f.to);
            float t = Motion.smooth(f.at);
            float x = f.fx + (to.x - f.fx) * t;
            float y = f.fy + (to.y - f.fy) * t - (float) Math.sin(t * Math.PI) * 14;
            g.pose().pushMatrix();
            g.pose().translate(x + 8, y + 8);
            g.pose().rotate((float) Math.sin(t * Math.PI) * (to.x > f.fx ? 0.5f : -0.5f));
            g.pose().translate(-8, -8);
            g.item(f.stack, 0, 0);
            g.pose().popMatrix();
        }
    }

    /** The lid of a chest swinging up, over what is inside. */
    public static void lid(GuiGraphicsExtractor g, AbstractContainerScreen<?> screen) {
        if (!(screen instanceof ContainerScreen) && !(screen instanceof ShulkerBoxScreen)) {
            return;
        }
        Has h = (Has) screen;
        State st = h.atlas$pack();
        float t = Motion.reduced() ? 1 : Motion.clamp01((Motion.time() - st.born) / 0.42f);
        float open = Motion.outBack(t);
        Mats mat = look(screen)[0];
        var s = mat.sprite();
        if (s == null) {
            return;
        }
        float x = -6;
        float w = h.atlas$wide() + 12;
        float end = bodyEnd(screen, h);
        float angle = open * 1.9f; // past upright
        float c = (float) Math.cos(angle);
        float back = (float) Math.sin(angle) * 14;
        float y0 = -6;
        float y1 = y0 + (end + 4) * c * (c > 0 ? 1 : 0.16f);
        Mesh m = Mesh.stone();
        int cols = 6;
        for (int i = 0; i < cols; i++) {
            float a = i / (float) cols;
            float e = (i + 1) / (float) cols;
            Slab.tile(m, s, x + w * a, y0, x - back + (w + back * 2) * a, y1, x - back + (w + back * 2) * e, y1, x + w * e, y0, 1, Math.min(1, Math.abs(y1 - y0) / 30),
                    mat.tint, c > 0 ? 1.0f - 0.3f * t : 0.5f, c > 0 ? 1.15f : 0.8f);
        }
        m.draw(g);
        float edge = Math.min(y0, y1);
        Mesh rim = Mesh.ink();
        rim.rect(x - back, edge - 1, x + w + back, edge, 0x70FFFFFF);
        rim.draw(g);
        if (c > 0.05f) {
            Mats latch = mat == Mats.TRAPPED ? Mats.REDSTONE : mat == Mats.COPPER || mat == Mats.COPPER1 || mat == Mats.COPPER2 || mat == Mats.OXIDE ? mat : Mats.IRON;
            Slab.cube(g, latch, latch, x + w * 0.5f, y1, 10, 0.785f, 0.4f, 1.1f, 1);
        }
    }

    /** What the pointer holds: it swings after the hand. */
    public static void carried(GuiGraphicsExtractor g, AbstractContainerScreen<?> screen, float mx, float my) {
        State st = ((Has) screen).atlas$pack();
        boolean has = !screen.getMenu().getCarried().isEmpty();
        if (!has) {
            st.carrying = false;
            return;
        }
        if (!st.carrying) {
            st.carrying = true;
            st.carryX = mx;
            st.carryY = my;
            st.carryTilt = 0;
        }
        float speed = (mx - st.carryX) / Math.max(0.004f, Motion.dt());
        st.carryX = mx;
        st.carryY = my;
        st.carryTilt = Motion.reduced() ? 0 : Motion.ease(st.carryTilt, Math.clamp(speed * 0.0011f, -0.6f, 0.6f), 10);
        Mesh m = Mesh.ink();
        m.glow(mx, my + 7, 11, 0x60000000);
        m.draw(g);
        g.pose().translate(mx, my - 5);
        g.pose().rotate(st.carryTilt);
        g.pose().scale(1.2f, 1.2f);
        g.pose().translate(-mx, -my + 5);
    }
}
