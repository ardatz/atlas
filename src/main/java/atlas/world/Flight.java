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

        Vec3 atlas$at();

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
    private static final Motion.Spring SHOULDER = new Motion.Spring(0, 80, 17);
    /** How far the rear view stands beside the head, seen from four blocks behind. */
    private static final float BESIDE = 0.95f;
    /** Over a shoulder the view stands this much closer than straight behind. */
    private static final float CLOSER = 0.35f;
    /** The room there is on that side; it closes at once and opens slowly, or the view would jump along a broken wall. */
    private static float room;
    /** One over the distance to what is looked at, and the place itself while the view is over a shoulder. */
    private static float near;
    private static Vec3 mark;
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

    /** True while the rear view stands over a shoulder and needs a crosshair of its own. */
    public static boolean shoulder() {
        return mark != null && place == Place.BEHIND && Atlas.Set.SHOULDER.on();
    }

    /** What the player looks at from his own eyes, which from beside him is not the middle of the picture. */
    public static Vec3 mark() {
        return mark;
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

    private static float shoulderAt(Place p, float reach) {
        return p != Place.BEHIND ? 0 : (Atlas.Set.SHOULDER.get() == 1 ? BESIDE : Atlas.Set.SHOULDER.get() == 2 ? -BESIDE : 0) * reach / 4;
    }

    private static float back(float reach) {
        return place != Place.BEHIND ? reach : reach * (1 - CLOSER * Motion.clamp01(Math.abs(SHOULDER.value) / (BESIDE * reach / 4)));
    }

    /** Steps to the right, or to the left if negative, as far as the blocks allow. */
    private static void aside(Rig cam, float yaw, float pitch, float want, float up) {
        float far = Math.abs(want);
        if (far < 0.01f) {
            room = 0;
            return;
        }
        cam.atlas$aim(yaw - 90 * Math.signum(want), 0);
        float free = Math.clamp(cam.atlas$reach(far + 0.12f) - 0.12f, 0, far);
        room = Motion.reduced() ? free : Math.min(free, room + Motion.dt() * 6);
        cam.atlas$slide(-room, up, 0);
        cam.atlas$aim(yaw, pitch);
    }

    /** Follows the player's own look to where it ends, the way the game itself picks what is hit. */
    private static void look(LivingEntity body, float partial) {
        Vec3 from = body.getEyePosition(partial);
        Vec3 dir = body.getViewVector(partial);
        var block = body.pick(96, partial, false);
        double far = Math.min(96, Math.sqrt(block.getLocation().distanceToSqr(from)));
        double scan = Math.min(far, 48);
        var foe = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(body, from, from.add(dir.scale(scan)),
                body.getBoundingBox().expandTowards(dir.scale(scan)).inflate(1), net.minecraft.world.entity.EntitySelector.CAN_BE_PICKED, scan * scan);
        if (foe != null) {
            far = Math.min(far, Math.sqrt(foe.getLocation().distanceToSqr(from)));
        }
        float to = 1 / (float) Math.max(0.3, far);
        near = mark == null || Motion.reduced() ? to : Motion.ease(near, to, 30);
        mark = from.add(dir.scale(1 / near));
    }

    /** Zoomed in, the picture is too narrow for a mark beside its middle: the view turns until the mark is the middle. */
    private static void centre(Rig cam, float yaw, float pitch) {
        float how = 1 - 1 / (float) Math.max(1, atlas.AtlasZoom.current());
        if (how < 0.005f || mark == null) {
            return;
        }
        Vec3 d = mark.subtract(cam.atlas$at());
        double flat = d.horizontalDistance();
        if (flat < 0.05 && Math.abs(d.y) < 0.05) {
            return;
        }
        float toYaw = flat < 0.05 ? yaw : (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        float toPitch = (float) -Math.toDegrees(Math.atan2(d.y, flat));
        cam.atlas$aim(yaw + Mth.wrapDegrees(toYaw - yaw) * how, Mth.lerp(how, pitch, toPitch));
    }

    /** The settled view from behind. Straight behind it is left as the game made it. */
    private static void behind(Rig cam, LivingEntity body, float reach, float partial) {
        if (place != Place.BEHIND || Math.abs(SHOULDER.value) < 0.01f) {
            mark = null;
            room = 0;
            return;
        }
        look(body, partial);
        cam.atlas$place(eyes);
        cam.atlas$aim(yaw, pitch);
        aside(cam, yaw, pitch, SHOULDER.value, 0);
        cam.atlas$slide(-cam.atlas$reach(back(reach)), 0, 0);
        centre(cam, yaw, pitch);
    }

    public static void fly(Rig cam, LivingEntity body, float reach, float partial) {
        boolean fresh = Motion.frameId() - frame > 20;
        frame = Motion.frameId();
        if (body != null && Arrival.here(body)) {
            DIST.snap(Arrival.fly(cam, body, eyes, yaw, pitch, partial));
            place = Place.EYES;
            turnTo = 0;
            TURN.snap(0);
            FREE.snap(0);
            SIDE.snap(0);
            SHOULDER.snap(0);
            room = 0;
            mark = null;
            active = true;
            return;
        }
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
            SHOULDER.snap(shoulderAt(place, reach));
            room = 9;
            if (to == null) {
                mark = null;
            } else {
                behind(cam, body, reach, partial);
            }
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
            SHOULDER.to(shoulderAt(place, reach));
            DIST.snap(place == Place.EYES ? 0 : back(reach));
            behind(cam, body, reach, partial);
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
            default -> back(reach);
        };
        float dist = Math.max(0, DIST.to(far));
        float free = FREE.to(place == Place.PAUSED || place == Place.PACK ? 1 : 0);
        float side = SIDE.to(place == Place.PACK ? 1 : 0);
        float beside = SHOULDER.to(shoulderAt(place, reach));
        float own = pitch * (float) Math.cos(Math.toRadians(turn));
        float tilt = Mth.lerp(Math.clamp(free, 0.0f, 1.0f), own, place == Place.PACK ? 6 : 16);
        cam.atlas$place(eyes);
        cam.atlas$aim(yaw + turn, tilt);
        // step aside first, so that you stand at the left of the picture, or at the right
        aside(cam, yaw + turn, tilt, 1.02f * side + beside, -0.38f * side);
        cam.atlas$slide(-(dist > 0.05f ? cam.atlas$reach(dist) : dist), 0, 0);
        if (place == Place.BEHIND && Atlas.Set.SHOULDER.on()) {
            look(body, partial);
            centre(cam, yaw + turn, tilt);
        } else {
            mark = null;
        }
        cam.atlas$outside(dist > 0.7f);
        if (place != Place.PAUSED && place != Place.PACK && Math.abs(dist - far) < 0.012f && Math.abs(turn - turnTo) < 0.35f && Math.abs(DIST.speed) < 0.06f
                && free < 0.01f && Math.abs(beside - shoulderAt(place, reach)) < 0.01f && Math.abs(TURN.speed) < 1.5f) {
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
