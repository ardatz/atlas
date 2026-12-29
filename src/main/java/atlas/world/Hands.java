package atlas.world;

import atlas.Atlas;
import atlas.Motion;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * The game draws the player's arm only while the hand is empty. Here the very same arm, in the same pose, stays when
 * something is held in the main hand: it is moved so that its fist closes on the spot the item is gripped at, and
 * goes along with it. A shield shows the arm of whichever hand has it. Everything else is left to the game.
 */
public final class Hands {
    /** Nearly as large as the game draws the empty one. */
    private static final float SIZE = 0.92f;
    /** The fist is a little further from the eye than where the game lets things float; this much larger they look as large as there. */
    private static final float TOOL = 1.55f;
    private static final float THING = 1.25f;
    private static final float BLOCK = 1.3f;
    /** How much lower than the empty hand a full one is held, so that it leaves the view free. */
    private static final float LOWER = 0.15f;
    /** Food at the mouth against food in the hand. */
    private static final float BITE = 0.42f;
    /** How far above the middle of a shield its handle is, in its pixels: it hangs low, the fist stays in sight. */
    public static final float BAR = 5;

    /** Where something is held. */
    private static final class Grip {
        final Vector3f at = new Vector3f();
        final Vector3f mid = new Vector3f(0.5f);
        /** The palm lies under it instead of closing round it. */
        boolean under;
        /** A block, large as it is. */
        boolean big;
        /** Neither a tool nor a pole: food, ingots. */
        boolean wide;
    }

    private static final Map<Object, Grip> GRIPS = new IdentityHashMap<>();
    private static final Matrix4f BASE = new Matrix4f();
    private static final PoseStack.Pose BASE_POSE = new PoseStack.Pose();
    private static final PoseStack.Pose POSE = new PoseStack.Pose();
    private static final Matrix4f INV = new Matrix4f();
    private static final Motion.Spring USE = new Motion.Spring(0, 200, 28);
    private static final Motion.Spring[] WORN = {new Motion.Spring(0, 200, 28), new Motion.Spring(0, 200, 28)};
    /** The arm comes from its own lower corner and leans in towards the middle of the picture. */
    /** The arm behind something in use or a shield: from its own side below, inward, whatever the item does. */
    private static final Vector3f REACH = new Vector3f(0.14f, -0.60f, 0.36f).normalize();
    /** Half of the height seen at a distance of one, with some to spare. */
    private static final float VIEW = 0.74f;
    private static final float LEAN = 0.26f;
    /** How far over the middle of the fist a crossbow lies, so that the two only touch. */
    private static final float ABOVE = 0.14f;
    private static final Vector3f UP = new Vector3f(0, 1, 0);
    private static final Vector3f BLADE = new Vector3f();
    private static final Quaternionf STILL = new Quaternionf();
    private static final Quaternionf TURN = new Quaternionf();
    private static final Matrix4f ARM = new Matrix4f();
    private static final Vector3f AT = new Vector3f();
    private static final Vector3f FIST = new Vector3f();
    private static final Vector3f ELBOW = new Vector3f();
    private static final Vector3f WAY = new Vector3f();
    /** The arm behind a shield is further from the eye in the same picture: slimmer, so that it does not hide what it holds. */
    private static final float BEHIND = 0.70f;
    /** How far from its usual place the fist that holds a lantern's chain is. */
    private static final Vector3f RAISED = new Vector3f(0.30f, 0.40f, -0.14f);
    /** How much that arm comes towards the eye for its height: upright, its fist a little ahead. */
    private static final float AHEAD = 0.20f;
    private static boolean straight;
    private static final Vector3f ACROSS = new Vector3f();
    private static final Matrix3f FROM = new Matrix3f();
    private static final Matrix3f TO = new Matrix3f();
    private static float size = SIZE;
    /** How far the arm in hand follows REACH instead of the resting pose. */
    private static float reach;

    private Hands() {
    }

    /** The shield about to be drawn is seen from inside, held by a bar a fist closes round. */
    public static boolean slim;

    public static boolean on() {
        return !Atlas.off() && Atlas.Set.HANDS.on();
    }

    /** Back to that space. */
    public static void back(PoseStack pose) {
        pose.last().set(BASE_POSE);
    }

    /** The space the arm lives in: remembered before the item moves away from it. */
    public static void base(PoseStack pose) {
        BASE_POSE.set(pose.last());
        BASE.set(pose.last().pose());
        straight = false;
    }

    /** Brings the item to where the fist of the game's empty hand rests, unless it is being used: then it moves as the game moves it. */
    public static void take(PoseStack pose, ItemStackRenderState item, ItemStack stack, boolean right, boolean using) {
        size = SIZE;
        int side = right ? 1 : -1;
        boolean crossbow = stack.is(Items.CROSSBOW);
        float free = 1 - Motion.clamp01(USE.to(using || crossbow && CrossbowItem.isCharged(stack) ? 1 : 0)); // a loaded one aims where the game aims it
        reach = 1 - free;
        Grip g = grip(item, stack);
        BASE.invert(INV);
        if (!crossbow) { // a crossbow at rest stays exactly where the game has it
            POSE.pose().identity().translate(side * 0.56f, -0.52f, -0.72f);
            POSE.normal().identity();
            item.layers[0].applyTransform(POSE);
            POSE.pose().transformPosition(g.at, AT);
            fist(side, 0, 0);
            FIST.y -= LOWER + (g.under ? 0.05f : 0.02f);
            FIST.x += side * 0.04f;
            TURN.identity();
            boolean bow = stack.is(Items.BOW);
            if (bow) {
                FIST.y += 0.10f;
                FIST.x -= side * 0.06f;
            }
            if (bow || stack.is(ItemTags.SWORDS)) { // blade, or both limbs, straight up
                POSE.pose().transformDirection(1, 1, 0, BLADE).normalize();
                TURN.rotationTo(BLADE, UP);
                TURN.slerp(STILL, 1 - free);
            }
            // changed where it rests, so that the game's own swing then carries it as it carries everything else
            pose.last().pose().translate(-side * 0.56f, 0.52f, 0.72f)
                    .translate((FIST.x - AT.x) * free, (FIST.y - AT.y) * free, (FIST.z - AT.z) * free)
                    .translate(AT).rotate(TURN).scale(g.big ? BLOCK : g.wide ? THING : TOOL).translate(-AT.x, -AT.y, -AT.z)
                    .translate(side * 0.56f, -0.52f, -0.72f);
        }
        if (free < 1 && stack.is(Items.BOW)) { // drawn: further off and further in, so that all of it is in the picture
            ARM.set(BASE).translate(side * -0.16f * (1 - free), -0.27f * (1 - free), -0.18f * (1 - free)).mul(INV).mul(pose.last().pose());
            pose.last().pose().set(ARM);
        }
        ItemUseAnimation use = stack.getUseAnimation();
        if (free < 1 && (use == ItemUseAnimation.EAT || use == ItemUseAnimation.DRINK)) {
            mouth(pose, 1 - free);
            POSE.set(pose.last());
            item.layers[0].applyTransform(POSE);
            POSE.pose().transformPosition(g.mid, AT); // in the space of the picture
            pose.last().pose().invert(ARM).transformPosition(AT);
            pose.last().pose().translate(AT).scale(1 - (1 - BITE) * (1 - free)).translate(-AT.x, -AT.y, -AT.z);
        }
        if (crossbow && free < 1) { // the game's own pose seen from the game's own angle, only higher in the picture, or the hand under it would be below it
            POSE.set(pose.last());
            item.layers[0].applyTransform(POSE);
            INV.mul(POSE.pose(), ARM);
            ARM.transformPosition(g.at, AT);
            float away = 0.2f * (1 - free) / AT.length();
            ARM.set(BASE).rotateX(0.15f * (1 - free)).translate(AT.x * away, AT.y * away, AT.z * away).mul(INV).mul(pose.last().pose());
            pose.last().pose().set(ARM);
        }
        POSE.set(pose.last());
        item.layers[0].applyTransform(POSE);
        INV.mul(POSE.pose(), ARM);
        ARM.transformPosition(g.at, AT);
        if (crossbow) { // under the stock, touching it, and a little to the side the arm comes from
            AT.add(side * (CrossbowItem.isCharged(stack) ? 0.11f : 0.05f), -ABOVE, 0);
        }
        if (g.under) {
            AT.add(side * 0.02f, 0.05f, 0.24f); // under the near edge, where it can be seen
        }
    }

    /** Food and drink go to the mouth, which is below the picture's middle, not to the eyes. */
    public static void mouth(PoseStack pose, float how) {
        BASE.invert(INV);
        ARM.set(BASE).translate(0, -0.12f * how, 0).mul(INV).mul(pose.last().pose());
        pose.last().pose().set(ARM);
    }

    /** A shield is held by the handle on its inner side: low and out of the way at rest, up and across the middle against a blow. */
    public static void shield(PoseStack pose, ItemStackRenderState item, boolean right, boolean using) {
        float rest = 1 - Motion.clamp01(WORN[right ? 0 : 1].to(using ? 1 : 0));
        size = BEHIND;
        reach = 1;
        BASE.invert(INV);
        // where its middle is with the hand still, and where it should be: as large as the game shows it, but beside the crosshair
        int side = right ? 1 : -1;
        POSE.pose().identity().translate(side * 0.56f, -0.52f, -0.72f);
        POSE.normal().identity();
        item.layers[0].applyTransform(POSE);
        POSE.pose().transformPosition(0, 0, 0, AT);
        FIST.set(side * (0.54f + 0.34f * rest), -0.60f - 0.40f * rest, -0.80f);
        ARM.set(BASE).translate(FIST).translate(-AT.x, -AT.y, -AT.z).mul(INV).mul(pose.last().pose());
        pose.last().pose().set(ARM);
        POSE.set(pose.last());
        item.layers[0].applyTransform(POSE);
        INV.mul(POSE.pose(), ARM);
        ARM.transformPosition(0, -BAR / 16, 2.5f / 16, AT); // closed round the bar of the handle
        slim = true;
    }

    /** Leaves the pose where the game's own arm has to be drawn for its fist to be at the grip and its other end out of sight. */
    public static void arm(PoseStack pose, boolean right, float attack, float equip) {
        int side = right ? 1 : -1;
        if (straight) {
            upright(side);
        }
        fist(side, attack, equip);
        ELBOW.sub(FIST);
        float length = ELBOW.length() * size;
        ELBOW.normalize();
        if (!straight) {
            TURN.rotationZ(side * LEAN);
        }
        TURN.transform(ELBOW, WAY);
        if (reach > 0) {
            WAY.lerp(BLADE.set(side * REACH.x, REACH.y, REACH.z), reach).normalize();
            STILL.rotationTo(ELBOW, WAY);
            TURN.slerp(STILL, reach);
            TURN.transform(ELBOW, WAY);
            STILL.identity();
        }
        // as long as it takes to reach the edge of the picture
        float fall = VIEW * WAY.z - WAY.y;
        float longer = fall < 0.05f ? 1 : Math.clamp((AT.y - VIEW * AT.z + 0.14f) / (fall * length), 1.0f, 2.6f) - 1;
        pose.last().set(BASE_POSE);
        pose.translate(AT.x, AT.y, AT.z);
        lengthen(longer);
        pose.last().pose().mul(ARM);
        pose.last().rotate(TURN);
        pose.scale(size, size, size);
        pose.translate(-FIST.x, -FIST.y, -FIST.z);
    }

    /** The turn that stands the resting arm up straight as seen, its faces square to the eye. */
    private static void upright(int side) {
        fist(side, 0, 0);
        ELBOW.sub(FIST).normalize();
        ARM.transformDirection(1, 0, 0, ACROSS).normalize();
        FROM.setColumn(0, ACROSS).setColumn(1, ELBOW).setColumn(2, ACROSS.cross(ELBOW, WAY));
        // things that come nearer drift outwards in the picture: as much as makes up for it
        WAY.set(-(FIST.x + side * RAISED.x) / -(FIST.z + RAISED.z) * AHEAD, -1, AHEAD).normalize();
        ACROSS.set(1, 0, 0).sub(BLADE.set(WAY).mul(WAY.x)).normalize();
        TO.setColumn(0, ACROSS).setColumn(1, WAY).setColumn(2, ACROSS.cross(WAY, BLADE));
        TURN.setFromNormalized(TO.mul(FROM.transpose()));
    }

    /** Makes ARM stretch things along WAY. */
    private static void lengthen(float longer) {
        ARM.identity();
        ARM.m00(1 + longer * WAY.x * WAY.x).m01(longer * WAY.x * WAY.y).m02(longer * WAY.x * WAY.z);
        ARM.m10(longer * WAY.y * WAY.x).m11(1 + longer * WAY.y * WAY.y).m12(longer * WAY.y * WAY.z);
        ARM.m20(longer * WAY.z * WAY.x).m21(longer * WAY.z * WAY.y).m22(1 + longer * WAY.z * WAY.z);
    }

    /** The usual arm, only held up a little: something hangs below its fist. Where that fist is. */
    public static Vector3f raise(boolean right, float attack, float equip) {
        int side = right ? 1 : -1;
        size = 1;
        straight = true;
        reach = 0;
        fist(side, 0, equip);
        // a blow only pushes it forward: it stays upright
        float push = (float) Math.sin(Math.sqrt(attack) * Math.PI);
        return AT.set(FIST).add(side * (RAISED.x - 0.12f * push), RAISED.y - 0.08f * push, RAISED.z - 0.22f * push);
    }

    /** Where the fist and the other end of the arm are in the game's own arm animation. */
    private static void fist(int side, float attack, float equip) {
        float root = (float) Math.sqrt(attack);
        float turn = (float) Math.sin(root * Math.PI);
        ARM.identity()
                .translate(side * (-0.3f * turn + 0.64000005f), 0.4f * (float) Math.sin(root * Math.PI * 2) - 0.6f - equip * 0.6f,
                        -0.4f * (float) Math.sin(attack * Math.PI) - 0.71999997f)
                .rotateY((float) Math.toRadians(side * 45))
                .rotateY((float) Math.toRadians(side * turn * 70))
                .rotateZ((float) Math.toRadians(side * Math.sin(attack * attack * Math.PI) * -20))
                .translate(-side, 3.6f, 3.5f)
                .rotateZ((float) Math.toRadians(side * 120))
                .rotateX((float) Math.toRadians(200))
                .rotateY((float) Math.toRadians(side * -135))
                .translate(side * 5.6f, 0, 0)
                .translate(-side * 5 / 16.0f, 2 / 16.0f, 0)
                .rotateZ(side * 0.1f)
                .transformPosition(-side / 16.0f, 8.5f / 16, 0, FIST);
        ARM.transformPosition(-side / 16.0f, -2.0f / 16, 0, ELBOW);
    }

    // ---- where things are held ---------------------------------------------------------------------------------------

    private static Grip grip(ItemStackRenderState item, ItemStack stack) {
        ItemStackRenderState.LayerRenderState layer = item.layers[0];
        Object key = layer.extents;
        Grip g = GRIPS.get(key);
        if (g == null) {
            if (GRIPS.size() > 300) {
                GRIPS.clear();
            }
            g = measure(layer.extents.get(), stack);
            GRIPS.put(key, g);
        }
        return g;
    }

    private static Grip measure(Vector3fc[] points, ItemStack stack) {
        Grip g = new Grip();
        Vector3f lo = new Vector3f(9);
        Vector3f hi = new Vector3f(-9);
        for (Vector3fc p : points) {
            lo.min(p);
            hi.max(p);
        }
        if (points.length == 0) {
            g.at.set(0.5f, 0.3f, 0.5f);
            return g;
        }
        g.mid.set(lo).add(hi).mul(0.5f);
        boolean flat = hi.z - lo.z < 0.13f;
        if (stack.is(Items.BOW)) {
            g.wide = true;
            g.at.set(4.2f / 16, 11.8f / 16, 0.5f);
            return g;
        }
        if (stack.is(Items.CROSSBOW)) {
            g.at.set(7.6f / 16, 8.4f / 16, 0.5f);
            return g;
        }
        if (!flat) {
            float w = Math.max(hi.x - lo.x, hi.z - lo.z);
            float h = hi.y - lo.y;
            if (w < 0.45f && h > 0.45f || h > w * 3) { // a pole of some kind
                g.at.set((lo.x + hi.x) / 2, lo.y + h * (h > 1.2f ? 0.5f : 0.24f), (lo.z + hi.z) / 2);
            } else {
                g.under = true;
                g.big = true;
                g.at.set((lo.x + hi.x) / 2, lo.y, (lo.z + hi.z) / 2);
            }
            return g;
        }
        // drawn flat: does it run corner to corner like a tool, or stand upright like a torch?
        float low = 9;
        float high = -9;
        float bottom = 9;
        for (Vector3fc p : points) {
            if (corner(p)) {
                continue;
            }
            low = Math.min(low, p.x() + p.y());
            high = Math.max(high, p.x() + p.y());
            bottom = Math.min(bottom, p.y());
        }
        boolean slant = low < 0.52f && high > 1.45f;
        float spread = 0;
        if (slant) {
            for (Vector3fc p : points) {
                if (!corner(p) && p.x() + p.y() < low + 0.36f) {
                    spread = Math.max(spread, Math.abs(p.x() - p.y()));
                }
            }
            slant = spread < 0.36f;
        }
        if (slant) {
            float at = low / 2 + 2.6f / 16;
            g.at.set(at, at, 0.5f);
        } else {
            float left = 9;
            float right = -9;
            for (Vector3fc p : points) {
                if (!corner(p) && p.y() < bottom + 0.2f) {
                    left = Math.min(left, p.x());
                    right = Math.max(right, p.x());
                }
            }
            g.wide = right - left >= 0.3f;
            g.at.set((left + right) / 2, bottom + (right - left < 0.3f ? 0.6f : 1.0f) / 16, 0.5f);
        }
        return g;
    }

    private static boolean corner(Vector3fc p) {
        return (p.x() < 0.001f || p.x() > 0.999f) && (p.y() < 0.001f || p.y() > 0.999f);
    }
}
