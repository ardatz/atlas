package atlas.world;

import atlas.Atlas;
import atlas.Motion;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * The camera as something that travels. Changing the view flies out of the head and round the shoulder; pausing
 * lets it drift round you; opening your pack brings it in front of you. Where you look is read fresh every frame, so
 * nothing about aiming waits for it, and the way back is always measured against the blocks in between.
 */
public final class Flight {
    /** What the real camera lets us do to it. */
    public interface Rig {
        void atlas$aim(float yaw, float pitch);

        void atlas$place(Vec3 at);

        void atlas$slide(float forward, float up, float right);

        float atlas$reach(float want);

        void atlas$outside(boolean outside);

        void atlas$roll(float radians);
    }

    private enum Place { EYES, BEHIND, FACING, PAUSED, PACK }

    private static final Motion.Spring DIST = new Motion.Spring(0, 90, 18.5f);
    private static final Motion.Spring TURN = new Motion.Spring(0, 70, 16);
    private static final Motion.Spring FREE = new Motion.Spring(0, 80, 17);
    private static final Motion.Spring SIDE = new Motion.Spring(0, 80, 17);
    private static final Motion.Spring ROLL = new Motion.Spring(0, 90, 15);
    private static final Motion.Spring DIP = new Motion.Spring(0, 190, 17);
    private static Place place = Place.EYES;
    private static float turnTo;
    private static boolean active;
    private static Vec3 eyes = Vec3.ZERO;
    private static float yaw;
    private static float pitch;
    private static int way = 1;
    private static boolean ground = true;
    private static double fall;
    private static long frame;

    private Flight() {
    }

    /** True while the view sits exactly where the game would put it. */
    public static boolean settled() {
        return !active;
    }

    /** How far out of the head the view is, 0 to 1. */
    public static float away() {
        return active ? Motion.clamp01(DIST.value / 0.7f) : 0;
    }

    public static boolean handsVisible(boolean first) {
        return (active ? DIST.value < 0.7f : first) && !atlas.Backdrop.covers(Minecraft.getInstance().gui.screen());
    }

    /** Widens the view a little while it is moving fast. */
    public static float swell() {
        return active ? 1 + Math.min(0.10f, Math.abs(DIST.speed) * 0.006f) : 1;
    }

    public static void eyes(Vec3 at, float y, float x) {
        eyes = at;
        yaw = y;
        pitch = x;
    }

    private static Place want(LivingEntity body) {
        Minecraft mc = Minecraft.getInstance();
        if (Atlas.Set.CAMERA.on() && body == mc.player && !Motion.reduced()) {
            Screen s = mc.gui.screen();
            if (s instanceof atlas.Pause || place == Place.PAUSED && atlas.Backdrop.covers(s)) { // and stays there from one screen to the next
                return Place.PAUSED;
            }
            if (s instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen) {
                return Place.PACK;
            }
        }
        CameraType t = mc.options.getCameraType();
        return t.isFirstPerson() ? Place.EYES : t.isMirrored() ? Place.FACING : Place.BEHIND;
    }

    private static float near(float to) {
        return to + Math.round((TURN.value - to) / 360) * 360;
    }

    public static void fly(Rig cam, LivingEntity body, float reach) {
        boolean fresh = Motion.frameId() - frame > 20;
        frame = Motion.frameId();
        Place to = body == null || body.isSleeping() || Atlas.off() ? null : want(body);
        boolean cut = to == null || !Atlas.Set.FLIGHT.on() && to != Place.PAUSED && to != Place.PACK && !active || Motion.reduced();
        if (cut || fresh) {
            active = false;
            place = to == null ? Place.EYES : to;
            if (place == Place.PAUSED || place == Place.PACK) {
                place = Place.EYES;
            }
            DIST.snap(place == Place.EYES ? 0 : reach);
            turnTo = place == Place.FACING ? 180 : 0;
            TURN.snap(turnTo);
            FREE.snap(0);
            SIDE.snap(0);
            return;
        }
        if (to != place) {
            boolean leaving = place == Place.EYES && DIST.value < 0.1f;
            if (leaving) {
                TURN.snap(0);
                way = -way;
            }
            switch (to) {
                case BEHIND -> {
                    turnTo = near(0);
                    if (leaving) {
                        TURN.kick(way * 260); // swings out over one shoulder instead of straight back
                    }
                }
                case FACING -> turnTo = Math.abs(TURN.value % 360) < 1 ? TURN.value + way * 180 : near(180);
                case PACK -> turnTo = near(180 - 34);
                case PAUSED -> turnTo = TURN.value + (leaving ? way * 145 : 25);
                default -> turnTo = near(0);
            }
            place = to;
            active = true;
        }
        if (!active) {
            DIST.snap(place == Place.EYES ? 0 : reach);
            return;
        }
        if (place == Place.PAUSED && Minecraft.getInstance().gui.screen() instanceof atlas.Pause) {
            turnTo += Motion.dt() * 5;
        }
        float turn = TURN.to(turnTo);
        float far = switch (place) {
            // going home it first comes round behind the head, then slips in
            case EYES -> Math.min(2.4f, Math.max(0, Math.abs(turn - turnTo) - 14) * 0.06f);
            case PAUSED -> 4.6f;
            case PACK -> 2.9f;
            default -> reach;
        };
        float dist = Math.max(0, DIST.to(far));
        float free = FREE.to(place == Place.PAUSED || place == Place.PACK ? 1 : 0);
        float side = SIDE.to(place == Place.PACK ? 1 : 0);
        float own = pitch * (float) Math.cos(Math.toRadians(turn));
        float tilt = Mth.lerp(Math.clamp(free, 0.0f, 1.0f), own, place == Place.PACK ? 6 : 16);
        cam.atlas$place(eyes);
        cam.atlas$aim(yaw + turn, tilt);
        if (side > 0.01f) {
            // step aside first, as far as the blocks allow, so that you stand at the left of the picture
            cam.atlas$aim(yaw + turn - 90, 0);
            float room = Math.max(0, cam.atlas$reach(1.02f * side) - 0.08f);
            cam.atlas$slide(-room, -0.38f * side, 0);
            cam.atlas$aim(yaw + turn, tilt);
        }
        cam.atlas$slide(-(dist > 0.05f ? cam.atlas$reach(dist) : dist), 0, 0);
        cam.atlas$outside(dist > 0.7f);
        if (place != Place.PAUSED && place != Place.PACK && Math.abs(dist - far) < 0.012f && Math.abs(turn - turnTo) < 0.35f && Math.abs(DIST.speed) < 0.06f
                && free < 0.01f && Math.abs(TURN.speed) < 1.5f) {
            active = false;
            TURN.snap(place == Place.FACING ? 180 : 0);
        }
    }

    /** Leaning into a strafe and giving way on landing, only in your own eyes. */
    public static void lean(Rig cam, LivingEntity body) {
        if (!(body instanceof LocalPlayer p) || active || Atlas.off() || !Atlas.Set.LEAN.on() || Motion.reduced()
                || !Minecraft.getInstance().options.getCameraType().isFirstPerson() || p.isSleeping()) {
            ROLL.snap(0);
            DIP.snap(0);
            return;
        }
        Vec3 v = p.getDeltaMovement();
        double r = Math.toRadians(p.getYRot());
        double across = v.x * Math.cos(r) + v.z * Math.sin(r);
        float roll = ROLL.to((float) Math.clamp(across * 0.075, -0.022, 0.022));
        if (!ground && p.onGround() && fall < -0.35) {
            DIP.kick((float) Math.max(-2.2, fall * 1.5));
        }
        ground = p.onGround();
        fall = v.y;
        float dip = Math.clamp(DIP.to(0), -0.16f, 0.05f);
        if (Math.abs(dip) > 0.001f) {
            cam.atlas$place(eyes.add(0, dip, 0));
        }
        if (Math.abs(roll) > 0.0004f) {
            cam.atlas$roll(roll);
        }
    }
}
