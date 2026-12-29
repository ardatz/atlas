package atlas;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelResource;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * The always-on compass in the top left corner. In the overworld it points home (the last bed slept in), in the nether at
 * the portal the player came through. The lock key pins the shown target so later beds or portals do not replace it.
 */
public final class AtlasCompass {
    public static final KeyMapping LOCK = new KeyMapping("key.atlas.compass_lock", InputConstants.Type.KEYBOARD,
            InputConstants.KEY_B, KeyMapping.Category.MISC);


    private static final Properties DATA = new Properties();
    private static boolean loaded;
    private static ResourceKey<Level> lastDimension;
    private static int portalSearchTicks;
    private static boolean dead;
    private static int aliveTicks;
    public static final KeyMapping PLACES = new KeyMapping("key.atlas.places", InputConstants.Type.KEYBOARD,
            InputConstants.KEY_N, KeyMapping.Category.MISC);

    private AtlasCompass() {
    }

    // ---- targets -----------------------------------------------------------------------------------------------------

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (mc.level == null || player == null) {
            lastDimension = null;
            portalSearchTicks = 0;
            return;
        }
        ResourceKey<Level> dimension = mc.level.dimension();
        if (lastDimension != null && lastDimension != dimension) {
            portalSearchTicks = dimension == Level.NETHER ? 200 : 0;
        }
        lastDimension = dimension;

        if (dimension == Level.OVERWORLD && player.isSleeping()) {
            player.getSleepingPos().ifPresent(bed -> remember(dimension, bed));
        }
        // the arrival position comes a few ticks after the new level; a portal block next to it tells a portal from a /tp
        if (portalSearchTicks > 0) {
            portalSearchTicks--;
            BlockPos feet = player.blockPosition();
            for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-2, -1, -2), feet.offset(2, 2, 2))) {
                if (mc.level.getBlockState(pos).is(Blocks.NETHER_PORTAL)) {
                    remember(dimension, feet);
                    portalSearchTicks = 0;
                    break;
                }
            }
        }
        forgetGone(mc, dimension);
        // the place of death gets its own compass until the player is back there
        if (player.isDeadOrDying()) {
            if (!dead) {
                dead = true;
                put(key(dimension, "death"), player.blockPosition());
            }
            aliveTicks = 0;
        } else {
            dead = false;
            aliveTicks++;
            int[] death = parse(DATA.getProperty(key(dimension, "death")));
            if (death != null && aliveTicks > 40
                    && player.distanceToSqr(death[0] + 0.5, death[1], death[2] + 0.5) < 25.0) {
                DATA.remove(key(dimension, "death"));
                save();
                player.sendOverlayMessage(Component.literal(atlas.AtlasLang.t("Öldüğün yere ulaştın")));
            }
        }
        while (PLACES.consumeClick()) {
            mc.gui.setScreen(new Places(null));
        }
        while (HudEditor.KEY.consumeClick()) {
            mc.gui.setScreen(new HudEditor(null));
        }
        while (LOCK.consumeClick()) {
            toggleLock(player, dimension);
        }
    }

    /**
     * Drops a home or portal target whose bed or portal has been broken. It can only be told while the chunk is loaded,
     * so a target broken from far away disappears on the next visit.
     */
    private static void forgetGone(Minecraft mc, ResourceKey<Level> dimension) {
        boolean nether = dimension == Level.NETHER;
        if (!nether && dimension != Level.OVERWORLD) {
            return;
        }
        for (String kind : new String[]{"last", "pin"}) {
            String key = key(dimension, kind);
            int[] at = parse(DATA.getProperty(key));
            if (at == null || !mc.level.getChunkSource().hasChunk(at[0] >> 4, at[2] >> 4)) {
                continue;
            }
            BlockPos pos = new BlockPos(at[0], at[1], at[2]);
            boolean there = false;
            if (nether) {
                // the portal target is where the player arrived, so the portal blocks are around it
                for (BlockPos near : BlockPos.betweenClosed(pos.offset(-2, -1, -2), pos.offset(2, 2, 2))) {
                    there |= mc.level.getBlockState(near).is(Blocks.NETHER_PORTAL);
                }
            } else {
                there = mc.level.getBlockState(pos).getBlock() instanceof BedBlock;
            }
            if (!there) {
                DATA.remove(key);
                save();
            }
        }
    }

    // ---- saved places ------------------------------------------------------------------------------------------------

    private static void put(String key, BlockPos pos) {
        DATA.setProperty(key, pos.getX() + "," + pos.getY() + "," + pos.getZ());
        save();
    }

    private static ResourceKey<Level> here() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? Level.OVERWORLD : mc.level.dimension();
    }

    public static List<String> places() {
        String prefix = key(here(), "place.");
        return DATA.stringPropertyNames().stream().filter(k -> k.startsWith(prefix))
                .map(k -> k.substring(prefix.length())).sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }

    public static void savePlace(String name) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            String clean = name.isBlank() ? atlas.AtlasLang.t("Yer ") + (places().size() + 1) : name.trim();
            put(key(here(), "place." + clean), player.blockPosition());
        }
    }

    public static void deletePlace(String name) {
        DATA.remove(key(here(), "place." + name));
        if (name.equals(selectedPlace())) {
            DATA.remove(key(here(), "selected"));
        }
        save();
    }

    public static void selectPlace(String name) {
        if (name == null) {
            DATA.remove(key(here(), "selected"));
        } else {
            DATA.setProperty(key(here(), "selected"), name);
        }
        save();
    }

    public static String selectedPlace() {
        return DATA.getProperty(key(here(), "selected"));
    }

    public static int placeDistance(String name) {
        LocalPlayer player = Minecraft.getInstance().player;
        int[] p = parse(DATA.getProperty(key(here(), "place." + name)));
        if (player == null || p == null) {
            return 0;
        }
        return (int) Math.round(Math.hypot(p[0] + 0.5 - player.getX(), p[2] + 0.5 - player.getZ()));
    }

    /**
     * A right click on a bed in the overworld sets the respawn point even when sleeping is refused (daytime, monsters), so
     * it counts as home. Sneaking with something in hand places a block against the bed instead.
     */
    public static void usedBlock(LocalPlayer player, BlockPos pos) {
        Level level = player.level();
        boolean placing = player.isSecondaryUseActive()
                && !(player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty());
        Block block = level.getBlockState(pos).getBlock();
        if (!player.isSpectator() && !placing && (block instanceof ChestBlock || block instanceof BarrelBlock
                || block instanceof ShulkerBoxBlock || block instanceof EnderChestBlock)) {
            AtlasChest.storageClicked();
        }
        if (level.dimension() == Level.OVERWORLD && !player.isSpectator() && !placing
                && level.getBlockState(pos).getBlock() instanceof BedBlock) {
            remember(Level.OVERWORLD, pos);
        }
    }

    private static void toggleLock(LocalPlayer player, ResourceKey<Level> dimension) {
        String pin = key(dimension, "pin");
        String message;
        if (DATA.remove(pin) != null) {
            message = atlas.AtlasLang.t("Pusula kilidi açıldı");
        } else {
            String last = DATA.getProperty(key(dimension, "last"));
            if (last == null) {
                message = atlas.AtlasLang.t("Kilitlenecek hedef yok");
            } else {
                DATA.setProperty(pin, last);
                message = atlas.AtlasLang.t("Pusula kilitlendi");
            }
        }
        save();
        player.sendOverlayMessage(Component.literal(message));
    }

    private static void remember(ResourceKey<Level> dimension, BlockPos pos) {
        load();
        String value = pos.getX() + "," + pos.getY() + "," + pos.getZ();
        if (!value.equals(DATA.setProperty(key(dimension, "last"), value))) {
            save();
        }
    }

    /** Targets are kept per server or singleplayer world, per dimension. */
    private static String key(ResourceKey<Level> dimension, String kind) {
        load();
        Minecraft mc = Minecraft.getInstance();
        String world = "?";
        if (mc.getSingleplayerServer() != null) {
            world = "sp:" + mc.getSingleplayerServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName();
        } else if (mc.getCurrentServer() != null) {
            world = "mp:" + mc.getCurrentServer().ip;
        }
        return world + "|" + dimension.identifier() + "|" + kind;
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("atlas-compass.properties");
    }

    private static void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        try (Reader r = Files.newBufferedReader(file())) {
            DATA.load(r);
        } catch (Exception ignored) {
            // nothing saved yet
        }
    }

    private static void save() {
        try (Writer w = Files.newBufferedWriter(file())) {
            DATA.store(w, "Atlas compass targets");
        } catch (Exception e) {
            System.err.println("[atlas] compass not saved: " + e);
        }
    }

    // ---- drawing -----------------------------------------------------------------------------------------------------

    /** A place marked on the horizon. */
    public record Flag(String name, int[] at, int color, boolean locked) {
    }

    private static final List<Flag> FLAGS = new ArrayList<>();
    private static long flagsAt = -100;
    private static Object flagsLevel;

    /** What the horizon shows in this dimension: home or the portal, the chosen place and the last death. */
    public static List<Flag> flags() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            FLAGS.clear();
            return FLAGS;
        }
        if (flagsLevel == mc.level && Math.abs(mc.player.tickCount - flagsAt) < 5) {
            return FLAGS;
        }
        flagsAt = mc.player.tickCount;
        flagsLevel = mc.level;
        FLAGS.clear();
        ResourceKey<Level> dimension = mc.level.dimension();
        boolean nether = dimension == Level.NETHER;
        String selected = DATA.getProperty(key(dimension, "selected"));
        String place = selected == null ? null : DATA.getProperty(key(dimension, "place." + selected));
        String pinned = DATA.getProperty(key(dimension, "pin"));
        int[] home = parse(pinned != null ? pinned : DATA.getProperty(key(dimension, "last")));
        if (home != null) {
            FLAGS.add(new Flag(nether ? AtlasLang.t("Portal") : AtlasLang.t("Ev"), home, nether ? 0xFFB77BE8 : 0xFFFFB347, pinned != null));
        }
        if (parse(place) != null) {
            FLAGS.add(new Flag(selected, parse(place), 0xFF55E6C8, false));
        }
        int[] death = parse(DATA.getProperty(key(dimension, "death")));
        if (death != null) {
            FLAGS.add(new Flag(AtlasLang.t("Ölüm"), death, 0xFFFF5A5A, false));
        }
        return FLAGS;
    }

    private static int[] parse(String value) {
        if (value == null) {
            return null;
        }
        try {
            String[] p = value.split(",");
            return new int[]{Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2])};
        } catch (RuntimeException e) {
            return null;
        }
    }
}
