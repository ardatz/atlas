package atlas;

import atlas.stage.Place;
import atlas.stage.Stage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

/** What is behind a screen: a place in the menu world, or the game itself seen by a camera of its own. */
public final class Backdrop {
    private static final Motion.Spring SHADE = new Motion.Spring(0, 160, 24);
    private static long shadeFrame;
    /** Darker behind lists and buttons than behind the row of blocks of a paused game. */
    private static float deep;
    private static float open = -1;

    private Backdrop() {
    }

    /** The place that goes with one of the game's own screens. */
    private static Place place(Screen s) {
        String n = s.getClass().getName();
        if (n.contains("worldselection") || n.contains("CreateFlat") || n.contains("CreateBuffet") || n.contains("PresetFlat")) {
            return Place.SUMMIT;
        }
        if (n.contains("multiplayer") || n.contains("ManageServer") || n.contains("DirectJoin") || n.contains("Disconnected")
                || n.contains("realms") || n.contains("friends") || n.contains("social")) {
            return Place.SERVERS;
        }
        if (n.contains("ConnectScreen")) {
            return Place.PASSAGE;
        }
        if (n.contains("Language") || n.contains("packs") || n.contains("Skin") || n.contains("Credits")) {
            return Place.DOCK;
        }
        if (n.contains("options") || n.contains("sodium") || n.contains("Options") || n.contains("Config")) {
            return Place.ANVIL;
        }
        return null;
    }

    /** Settings and the like: a screen that has nothing to do with what the game screen shows, which then steps back. */
    public static boolean covers(Screen s) {
        return s != null && !Atlas.off() && !s.isInGameUi() && !(s instanceof net.minecraft.client.gui.screens.ChatScreen)
                && !(s instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen)
                && !(s instanceof net.minecraft.client.gui.screens.DeathScreen)
                && !(s instanceof net.minecraft.client.gui.screens.LevelLoadingScreen);
    }

    /** Whether such a screen has been there long enough for the pieces of the game screen to have slid away. */
    public static boolean covered() {
        if (!covers(Minecraft.getInstance().gui.screen())) {
            open = -1;
            return false;
        }
        if (open < 0) {
            open = Motion.time();
        }
        return Motion.reduced() || Math.abs(Motion.time() - open) > 0.4f;
    }

    public static void screen(GuiGraphicsExtractor g, Screen s, int width, int height, float mx, float my) {
        if (Minecraft.getInstance().level != null) {
            game(g, width, height, 1.0f);
            return;
        }
        Place p = place(s);
        if (p == Place.PASSAGE && Voyage.portal()) {
            Journey.scene(g, width, height, false);
            return;
        }
        Stage.go(p == null ? Stage.place() : p);
        Stage.veil(p == null ? 0.4f : 0.10f, p == Place.PASSAGE ? 0.0f : 0.22f);
        Stage.show(g, width, height, mx, my);
    }

    /** The running game stays visible; only the edges darken so that blocks in front of it stand out. */
    public static void game(GuiGraphicsExtractor g, int width, int height, float strength) {
        long f = Motion.frameId();
        if (f - shadeFrame > 5) {
            SHADE.snap(0);
        }
        if (f != shadeFrame) {
            SHADE.to(1);
        }
        shadeFrame = f;
        float a = Motion.clamp01(SHADE.value) * strength;
        int edge = (int) (170 * a) << 24 | 0x06070C;
        Screen s = Minecraft.getInstance().gui.screen();
        deep = Motion.ease(deep, covers(s) && !(s instanceof Pause) ? 1 : 0, 9);
        int mid = (int) ((52 + 78 * deep) * a) << 24 | 0x06070C;
        Mesh m = Mesh.ink();
        float ix = width * 0.24f;
        float iy = height * 0.26f;
        m.quad(0, 0, ix, iy, width - ix, iy, width, 0, edge, mid, mid, edge);
        m.quad(ix, height - iy, 0, height, width, height, width - ix, height - iy, mid, edge, edge, mid);
        m.quad(0, 0, 0, height, ix, height - iy, ix, iy, edge, edge, mid, mid);
        m.quad(width - ix, iy, width - ix, height - iy, width, height, width, 0, mid, mid, edge, edge);
        m.quad(ix, iy, ix, height - iy, width - ix, height - iy, width - ix, iy, mid);
        m.draw(g);
    }
}
