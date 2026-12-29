package atlas;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/** What the interface sounds like: the game's own blocks being touched, placed and broken. */
public final class Sfx {
    private static long lastHover;
    private static long lastTick;

    private Sfx() {
    }

    private static void play(SoundEvent sound, float pitch, float volume) {
        Minecraft mc = Minecraft.getInstance();
        if (Atlas.Set.SOUND.on() && !Atlas.off() && mc.isGameLoadFinished()) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
        }
    }

    private static float vary(float pitch) {
        return pitch + ((float) Math.random() - 0.5f) * 0.08f;
    }

    public static void hover() {
        long now = System.nanoTime();
        if (now - lastHover > 45_000_000L) {
            lastHover = now;
            play(SoundEvents.DEEPSLATE_TILES_HIT, vary(1.7f), 0.10f);
        }
    }

    public static void press() {
        play(SoundEvents.DEEPSLATE_TILES_PLACE, vary(1.25f), 0.35f);
    }

    public static void on() {
        play(SoundEvents.COPPER_BULB_TURN_ON, 1.1f, 0.35f);
    }

    public static void off() {
        play(SoundEvents.COPPER_BULB_TURN_OFF, 0.95f, 0.35f);
    }

    /** A slider passing a notch. */
    public static void notch(float value) {
        long now = System.nanoTime();
        if (now - lastTick > 28_000_000L) {
            lastTick = now;
            play(SoundEvents.AMETHYST_BLOCK_HIT, 0.7f + value * 1.1f, 0.18f);
        }
    }

    public static void open() {
        play(SoundEvents.DEEPSLATE_BRICKS_PLACE, vary(0.8f), 0.4f);
    }

    public static void close() {
        play(SoundEvents.DEEPSLATE_BRICKS_BREAK, vary(1.1f), 0.22f);
    }

    /** The camera sets off to another place. */
    public static void fly() {
        play(SoundEvents.ENDER_DRAGON_FLAP, 1.35f, 0.10f);
    }

    public static void land(float pitch) {
        play(SoundEvents.STONE_PLACE, pitch, 0.35f);
    }

    public static void crack() {
        play(SoundEvents.STONE_HIT, vary(0.9f), 0.25f);
    }

    public static void shatter() {
        play(SoundEvents.DEEPSLATE_BREAK, vary(0.8f), 0.5f);
    }

    public static void chime(float pitch) {
        play(SoundEvents.AMETHYST_BLOCK_CHIME, pitch, 0.5f);
    }

    public static void piston(boolean out) {
        play(out ? SoundEvents.PISTON_EXTEND : SoundEvents.PISTON_CONTRACT, vary(1.4f), 0.10f);
    }

    public static void portal() {
        play(SoundEvents.PORTAL_TRIGGER, 1.5f, 0.12f);
    }

    public static void grab() {
        play(SoundEvents.ITEM_FRAME_REMOVE_ITEM, vary(1.4f), 0.22f);
    }

    public static void put() {
        play(SoundEvents.ITEM_FRAME_ADD_ITEM, vary(1.3f), 0.25f);
    }
}
