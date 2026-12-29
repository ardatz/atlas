package atlas.world;

import atlas.Atlas;
import atlas.Motion;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * The game draws the player's arm only while the hand is empty. Here the very same arm, in the same pose, stays when
 * something is held in the main hand: it is moved so that its fist closes on the spot the item is gripped at, and
 * goes along with it. Everything else about hands is left to the game.
 */
public final class Hands {
    /** The arm as large as the game draws it would cover what it holds. */
    private static final float SIZE = 0.62f;

    /** Where something is held. */
    private static final class Grip {
        final Vector3f at = new Vector3f();
        /** The palm lies under it instead of closing round it. */
        boolean under;
    }

    private static final Map<Object, Grip> GRIPS = new IdentityHashMap<>();
    private static final Matrix4f BASE = new Matrix4f();
    private static final PoseStack.Pose BASE_POSE = new PoseStack.Pose();
    private static final PoseStack.Pose POSE = new PoseStack.Pose();
    private static final Matrix4f INV = new Matrix4f();
    private static final Motion.Spring USE = new Motion.Spring(0, 200, 28);
    private static boolean shield;
    private static final Matrix4f ARM = new Matrix4f();
    private static final Vector3f AT = new Vector3f();
    private static final Vector3f FIST = new Vector3f();

    private Hands() {
    }

    public static boolean on() {
        return !Atlas.off() && Atlas.Set.HANDS.on();
    }

    /** The space the arm lives in: remembered before the item moves away from it. */
    public static void base(PoseStack pose) {
        BASE_POSE.set(pose.last());
        BASE.set(pose.last().pose());
    }

    /** Brings the item to where the fist of the game's empty hand rests, unless it is being used: then it moves as the game moves it. */
    public static void take(PoseStack pose, ItemStackRenderState item, ItemStack stack, boolean right, boolean using) {
        int side = right ? 1 : -1;
        float free = 1 - Motion.clamp01(USE.to(using ? 1 : 0));
        shield = stack.is(Items.SHIELD);
        Grip g = grip(item, stack);
        BASE.invert(INV);
        if (!shield && free > 0.001f) {
            POSE.pose().identity().translate(side * 0.56f, -0.52f, -0.72f);
            POSE.normal().identity();
            item.layers[0].applyTransform(POSE);
            POSE.pose().transformPosition(g.at, AT);
            fist(side, 0, 0);
            FIST.y -= g.under ? 0.05f : 0.02f;
            FIST.x += side * 0.04f;
            ARM.set(BASE).translate((FIST.x - AT.x) * free, (FIST.y - AT.y) * free, (FIST.z - AT.z) * free).mul(INV).mul(pose.last().pose());
            pose.last().pose().set(ARM);
        }
        POSE.set(pose.last());
        item.layers[0].applyTransform(POSE);
        INV.mul(POSE.pose(), ARM);
        if (shield) {
            edge(item.layers[0].extents.get(), side);
        } else {
            ARM.transformPosition(g.at, AT);
            if (g.under) {
                AT.add(side * 0.03f, 0.03f, 0.17f); // under the near edge, where it can be seen
            }
        }
    }

    /** A shield is held by its outer edge, or the arm would lie across the front of it. */
    private static void edge(Vector3fc[] points, int side) {
        float x = -9;
        float top = -9;
        float z = 0;
        for (Vector3fc p : points) {
            ARM.transformPosition(p, FIST);
            if (FIST.x * side > x) {
                x = FIST.x * side;
                z = FIST.z;
            }
            top = Math.max(top, FIST.y);
        }
        AT.set(side * (x + 0.02f), top - 0.22f, z);
    }

    /** Leaves the pose where the game's own arm has to be drawn for its fist to be at the grip. */
    public static void arm(PoseStack pose, boolean right, float attack, float equip) {
        fist(right ? 1 : -1, attack, equip);
        pose.last().set(BASE_POSE);
        pose.translate(AT.x, AT.y, AT.z);
        pose.scale(SIZE, SIZE, SIZE);
        pose.translate(-FIST.x, -FIST.y, -FIST.z);
    }

    /** Where the fist ends up in the game's own arm animation. */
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
        boolean flat = hi.z - lo.z < 0.13f;
        if (stack.is(Items.BOW)) {
            g.at.set(4.2f / 16, 11.8f / 16, 0.5f);
            return g;
        }
        if (stack.is(Items.CROSSBOW)) {
            g.at.set(11.6f / 16, 4.4f / 16, 0.5f);
            return g;
        }
        if (!flat) {
            float w = Math.max(hi.x - lo.x, hi.z - lo.z);
            float h = hi.y - lo.y;
            if (w < 0.45f && h > 0.45f || h > w * 3) { // a pole of some kind
                g.at.set((lo.x + hi.x) / 2, lo.y + h * (h > 1.2f ? 0.5f : 0.24f), (lo.z + hi.z) / 2);
            } else {
                g.under = true;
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
            g.at.set((left + right) / 2, bottom + (right - left < 0.3f ? 0.6f : 1.0f) / 16, 0.5f);
        }
        return g;
    }

    private static boolean corner(Vector3fc p) {
        return (p.x() < 0.001f || p.x() > 0.999f) && (p.y() < 0.001f || p.y() > 0.999f);
    }
}
