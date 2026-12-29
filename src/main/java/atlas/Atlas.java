package atlas;

import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** The settings of the mod. Every one is a number so that one screen can show them all. */
public final class Atlas {
    public enum Set {
        /** 0 off, 1 reduced, 2 medium, 3 full. */
        MOTION("animation", 3, 4),
        SOUND("sound", 1, 2),
        /** The real camera moves while the game is paused or the inventory is open. */
        CAMERA("camera", 1, 2),
        /** 0 automatic, 1 low, 2 medium, 3 high. */
        QUALITY("quality", 0, 4),
        HOTBAR("hud.hotbar", 1, 2),
        VITALS("hud.vitals", 1, 2),
        NUMBERS("hud.numbers", 1, 2),
        /** Hearts and haunches one by one instead of two channels. */
        ICONS("hud.icons", 0, 2),
        SATURATION("hud.saturation", 1, 2),
        EFFECTS("hud.effects", 1, 2),
        CROSSHAIR("hud.crosshair", 1, 2),
        HORIZON("hud.horizon", 1, 2),
        INFO("hud.info", 1, 2),
        CHAT("hud.chat", 1, 2),
        TABLIST("hud.tablist", 1, 2),
        BOSS("hud.boss", 1, 2),
        SIDEBAR("hud.sidebar", 1, 2),
        DURABILITY("hud.durability", 1, 2),
        MOUSE("mouse", 1, 2),
        /** F5 flies the camera instead of cutting. */
        FLIGHT("world.flight", 1, 2),
        /** Where the view from behind stands: 0 straight behind as the game has it, 1 over the right shoulder, 2 over the left. */
        SHOULDER("world.shoulder", 1, 3),
        /** Arms with elbows, wrists and fingers. */
        HANDS("world.hands", 1, 2),
        /** The view leans into strafing and gives way on landing. */
        LEAN("world.lean", 1, 2),
        /** The whole mod steps aside, as if it were not installed. */
        VANILLA("vanilla", 0, 2);

        public final String key;
        public final int count;
        private int value;

        Set(String key, int value, int count) {
            this.key = key;
            this.value = value;
            this.count = count;
        }

        public int get() {
            return value;
        }

        public boolean on() {
            return value != 0;
        }

        public void next() {
            set((value + 1) % count);
        }

        public void set(int v) {
            value = Math.floorMod(v, count);
            save();
        }
    }

    static {
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(file())) {
            p.load(r);
            String old = p.getProperty("motion"); // up to the first 2.0.0: reduced, calm, full
            if (old != null && p.getProperty(Set.MOTION.key) == null) {
                p.setProperty(Set.MOTION.key, Integer.toString(Integer.parseInt(old.trim()) + 1));
            }
            for (Set s : Set.values()) {
                String v = p.getProperty(s.key);
                if (v != null) {
                    s.value = Math.clamp(Integer.parseInt(v.trim()), 0, s.count - 1);
                }
            }
        } catch (Exception ignored) {
            // first run, or a damaged file: defaults
        }
    }

    private Atlas() {
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("atlas.properties");
    }

    private static void save() {
        Properties p = new Properties();
        for (Set s : Set.values()) {
            p.setProperty(s.key, Integer.toString(s.value));
        }
        try (Writer w = Files.newBufferedWriter(file())) {
            p.store(w, "Atlas");
        } catch (Exception e) {
            System.err.println("[atlas] settings not saved: " + e);
        }
    }

    /** Whether the mod is stepping aside. */
    public static boolean off() {
        return Set.VANILLA.value != 0;
    }
}
