package atlas.world;

import atlas.Atlas;
import atlas.Motion;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Hands that hold things. Each item is asked where it would be gripped; a fist in the player's own skin is closed
 * round that spot, and the forearm runs from there to an elbow just out of sight, so the hand goes wherever the
 * item goes: swings, equips, bites, drawn strings.
 */
public final class Hands {
    /** Size of one skin pixel of the hand. */
    private static final float PX = 0.0475f;

    /** Where and how something is held. */
    private static final class Grip {
        final Vector3f at = new Vector3f();
        final Vector3f axis = new Vector3f(0, 1, 0);
        float thick = 0.7f;
        float curl = 1;
        /** The palm lies under it instead of closing round it. */
        boolean under;
    }

    /** One hand's surface for this frame. */
    private static final class Shape {
        final float[] v = new float[40 * 24 * 9];
        int n;
    }

    private static final Shape RIGHT = new Shape();
    private static final Shape LEFT = new Shape();
    private static final Shape RIGHT_OVER = new Shape();
    private static final Shape LEFT_OVER = new Shape();
    private static final Map<Object, Grip> GRIPS = new IdentityHashMap<>();
    private static final Matrix4f BASE = new Matrix4f();
    private static final Matrix4f INV = new Matrix4f();
    private static final Matrix4f M = new Matrix4f();
    private static final PoseStack.Pose POSE = new PoseStack.Pose();
    private static final PoseStack.Pose BASE_POSE = new PoseStack.Pose();

    private static final Vector3f O = new Vector3f();
    private static final Vector3f X = new Vector3f();
    private static final Vector3f A = new Vector3f();
    private static final Vector3f N = new Vector3f();
    private static final Vector3f F = new Vector3f();
    private static float lower;

    private Hands() {
    }

    public static boolean on() {
        return !Atlas.off() && Atlas.Set.HANDS.on();
    }

    /** The space both hands live in: remembered before an item moves away from it. */
    public static void base(PoseStack pose, float equip) {
        BASE.set(pose.last().pose());
        BASE_POSE.set(pose.last());
        BASE.invert(INV);
        lower = equip;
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
            g.axis.set(1, 1, 0).normalize();
            return g;
        }
        if (stack.is(Items.CROSSBOW)) {
            g.at.set(11.6f / 16, 4.4f / 16, 0.5f);
            g.axis.set(-1, 1, 0).normalize();
            g.thick = 0.9f;
            return g;
        }
        if (!flat) {
            float w = Math.max(hi.x - lo.x, hi.z - lo.z);
            float h = hi.y - lo.y;
            if (w < 0.45f && h > 0.45f || h > w * 3) { // a pole of some kind
                g.at.set((lo.x + hi.x) / 2, lo.y + h * (h > 1.2f ? 0.5f : 0.24f), (lo.z + hi.z) / 2);
                g.thick = Math.clamp(w * 5, 0.7f, 1.6f);
            } else {
                g.under = true;
                g.curl = 0.34f;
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
            float at = low / 2 + 3.7f / 16;
            g.at.set(at, at, 0.5f);
            g.axis.set(1, 1, 0).normalize();
        } else {
            float left = 9;
            float right = -9;
            for (Vector3fc p : points) {
                if (!corner(p) && p.y() < bottom + 0.2f) {
                    left = Math.min(left, p.x());
                    right = Math.max(right, p.x());
                }
            }
            g.at.set((left + right) / 2, bottom + (right - left < 0.3f ? 4.2f : 2.4f) / 16, 0.5f);
            g.curl = right - left > 0.3f ? 0.72f : 1;
        }
        return g;
    }

    private static boolean corner(Vector3fc p) {
        return (p.x() < 0.001f || p.x() > 0.999f) && (p.y() < 0.001f || p.y() > 0.999f);
    }

    // ---- drawing -----------------------------------------------------------------------------------------------------

    /** Called where the game is about to draw an item, with the pose it will use. */
    public static void hold(PoseStack pose, SubmitNodeCollector out, int light, HumanoidArm arm, ItemStackRenderState item, ItemStack stack,
                            AvatarRenderState who, boolean using, float use) {
        if (who.isInvisible || item.isEmpty()) {
            return;
        }
        boolean right = arm == HumanoidArm.RIGHT;
        Grip g = grip(item, stack);
        boolean board = stack.is(Items.SHIELD);
        if (g.under && !board) {
            pose.translate(right ? -0.02f : 0.02f, 0.10f, 0);
            pose.scale(0.78f, 0.78f, 0.78f);
        }
        POSE.set(pose.last());
        item.layers[0].applyTransform(POSE);
        INV.mul(POSE.pose(), M);
        float side = right ? 1 : -1;
        if (board) {
            rim(item.layers[0].extents.get(), side);
        } else {
            M.transformPosition(g.at, O);
            M.transformDirection(g.axis, A).normalize();
        }
        boolean bow = using && stack.getUseAnimation() == ItemUseAnimation.BOW;
        if (g.under && !board) {
            // under the near corner, thumb up its side
            M.transformDirection(0, 1, 0, N).normalize();
            O.add(side * 0.125f, 0.03f, 0.085f);
            elbow(side, O);
            X.set(F).negate();
            X.sub(new Vector3f(N).mul(N.dot(X))).normalize();
            cross(right, X, N, A);
            draw(right, out, light, who, g.curl, 0.05f, 0.9f);
            return;
        }
        elbow(side, O);
        X.set(F).negate();
        X.sub(new Vector3f(A).mul(A.dot(X))).normalize();
        cross(right, A, X, N);
        draw(right, out, light, who, board ? 1 : g.curl, board ? 1.1f : g.thick, 0);
        if (bow || stack.is(Items.CROSSBOW) && using) {
            // the other hand pulls the string back
            float back = Math.clamp(use, 0.0f, 1.0f);
            float sx = stack.is(Items.CROSSBOW) ? 9.0f - back * 1.5f : 8.8f + back * 3.4f;
            float sy = stack.is(Items.CROSSBOW) ? 8.0f + back * 1.5f : 7.2f - back * 3.4f;
            M.transformPosition(sx / 16, sy / 16, 0.5f, O);
            M.transformDirection(1, 1, 0, A).normalize();
            O.z = Math.min(O.z, -0.40f);
            F.set(side * 0.35f, -1, 0.12f).normalize();
            X.set(F).negate();
            X.sub(new Vector3f(A).mul(A.dot(X))).normalize();
            cross(!right, A, X, N);
            size = 0.72f;
            draw(!right, out, light, who, 0.95f, 0.35f, 0);
            size = 1;
        }
    }

    /** A shield is held by its inner edge, a little below the middle. */
    private static void rim(Vector3fc[] points, float side) {
        E1.set(9);
        E2.set(-9);
        for (Vector3fc p : points) {
            E1.min(p);
            E2.max(p);
        }
        float z = (E1.z + E2.z) * 0.5f;
        M.transformPosition(E1.x, (E1.y + E2.y) * 0.5f, z, O);
        M.transformPosition(E2.x, (E1.y + E2.y) * 0.5f, z, P);
        if (P.x * side < O.x * side) {
            O.set(P);
        }
        O.x += side * 0.02f;
        M.transformDirection(0, 1, 0, A).normalize();
        if (A.y < 0) {
            A.negate();
        }
        O.fma(-0.12f, A);
    }

    /** Held things sit a little higher and further in than the game puts them, so the hand comes into view. */
    public static void raise(PoseStack pose, HumanoidArm arm) {
        pose.translate(arm == HumanoidArm.RIGHT ? -0.035f : 0.035f, 0.105f, -0.05f);
    }

    /** An empty hand, half open, held where an item would be. */
    public static void empty(PoseStack pose, SubmitNodeCollector out, int light, HumanoidArm arm, AvatarRenderState who, float swing, float equip) {
        boolean right = arm == HumanoidArm.RIGHT;
        float side = right ? 1 : -1;
        float s = (float) Math.sqrt(swing);
        float punch = (float) Math.sin(s * Math.PI);
        float idle = Motion.idle();
        float t = Motion.time();
        O.set(side * (0.52f - punch * 0.34f), -0.50f - equip * 0.6f + 0.20f * (float) Math.sin(s * Math.PI * 2) + punch * 0.12f
                + 0.006f * idle * (float) Math.sin(t * 1.7f), -0.80f - 0.32f * (float) Math.sin(swing * Math.PI));
        A.set(-side * (0.50f - punch * 0.3f), 0.80f, -0.32f).normalize();
        elbow(side, O);
        X.set(F).negate();
        X.sub(new Vector3f(A).mul(A.dot(X))).normalize();
        cross(right, A, X, N);
        draw(right, out, light, who, 0.52f + punch * 0.5f + 0.05f * idle * (float) Math.sin(t * 1.1f), 0.6f, 0.15f);
    }

    /** Hands at the lower corners of an open map; the pose is the map's own, 128 to a side, y down. */
    public static void map(PoseStack pose, SubmitNodeCollector out, int light, boolean right, AvatarRenderState who) {
        if (who == null || who.isInvisible) {
            return;
        }
        INV.mul(pose.last().pose(), M);
        float side = right ? 1 : -1;
        M.transformPosition(64 + side * 66, 104, 0, O);
        M.transformDirection(0, -1, 0, A).normalize();
        A.add(-side * 0.35f, 0, 0).normalize();
        elbow(side, O);
        X.set(F).negate();
        X.sub(new Vector3f(A).mul(A.dot(X))).normalize();
        cross(right, A, X, N);
        draw(right, out, light, who, 0.18f, 0.25f, 0);
    }

    private static void elbow(float side, Vector3f from) {
        F.set(side * 1.02f, -1.30f - lower * 0.5f, 0.02f).sub(from).normalize();
    }

    private static void cross(boolean right, Vector3f a, Vector3f b, Vector3f to) {
        if (right) {
            a.cross(b, to);
        } else {
            b.cross(a, to);
        }
    }

    // ---- the hand itself ---------------------------------------------------------------------------------------------

    private static float size = 1;
    private static boolean rightNow;
    private static boolean slim;
    private static float u0;
    private static float v0;
    private static float grow;
    private static Shape shape;
    private static final Vector3f D = new Vector3f();
    private static final Vector3f S = new Vector3f();
    private static final Vector3f T = new Vector3f();
    private static final Vector3f P = new Vector3f();
    private static final Vector3f E1 = new Vector3f();
    private static final Vector3f E2 = new Vector3f();
    private static final float[] C = new float[24];

    private static void draw(boolean right, SubmitNodeCollector out, int light, AvatarRenderState who, float curl, float thick, float open) {
        slim = who.skin.model() == PlayerModelType.SLIM;
        rightNow = right;
        boolean sleeve = right ? who.showRightSleeve : who.showLeftSleeve;
        u0 = right ? 40 : 32;
        v0 = right ? 16 : 48;
        grow = 0;
        shape = right ? RIGHT : LEFT;
        shape.n = 0;
        build(curl, thick, open);
        send(out, light, who, shape);
        if (sleeve) {
            if (right) {
                v0 += 16;
            } else {
                u0 += 16;
            }
            grow = 0.17f;
            shape = right ? RIGHT_OVER : LEFT_OVER;
            shape.n = 0;
            build(curl, thick, open);
            send(out, light, who, shape);
        }
    }

    private static void send(SubmitNodeCollector out, int light, AvatarRenderState who, Shape s) {
        PoseStack stack = new PoseStack();
        stack.last().set(BASE_POSE);
        out.submitCustomGeometry(stack, RenderTypes.entityTranslucent(who.skin.body().texturePath()), (pose, buffer) -> write(pose, buffer, s, light));
    }

    private static void write(PoseStack.Pose pose, VertexConsumer b, Shape s, int light) {
        float[] v = s.v;
        for (int i = 0; i < s.n; i += 9) {
            int c = (int) (v[i + 8] * 255);
            b.addVertex(pose, v[i], v[i + 1], v[i + 2]).setColor(0xFF000000 | c << 16 | c << 8 | c).setUv(v[i + 3], v[i + 4])
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, v[i + 5], v[i + 6], v[i + 7]);
        }
    }

    private static final float[] LONG = {1.55f, 1.9f, 2.0f, 1.8f};

    private static void build(float curl, float thick, float open) {
        float half = slim ? 1.35f : 1.7f;
        float palmZ = -thick - 0.85f;
        // forearm, from the wrist back towards the elbow, a little thinner at the wrist
        E1.set(-2.0f, 0, palmZ);
        world(E1, P);
        E2.set(P).fma(PX * size * 11.5f, F);
        T.set(A).sub(new Vector3f(F).mul(F.dot(A))).normalize();
        limb(E2, P, T, 2.15f, half + 0.15f, 1.85f, half - 0.35f, 20, 29.3f, 0.80f, 1.0f);
        // palm
        seg(-2.5f, 0, palmZ, 1, 0, 0, 3.7f, 1.95f, 0.95f, 2.0f, 0.85f, 28.2f, 30.2f, 0.94f, 1.0f, -2, 2);
        // four fingers, each with its own length and three joints
        for (int i = 0; i < 4; i++) {
            float y = -1.5f + i;
            float c = curl * (1 + (1.5f - i) * 0.05f) + (i == 3 ? -0.05f * open : 0);
            float a1 = c * 1.30f;
            float a2 = a1 + c * 1.45f;
            float a3 = a2 + c * 0.75f;
            float len = LONG[i];
            float x = 0.95f;
            float z = palmZ;
            float tone = 0.93f + (i % 2) * 0.05f;
            x = finger(x, y, z, a1, len, 0.47f, 0.60f, 0.47f, 0.52f, 29.6f, 30.8f, tone);
            z = fz;
            x = finger(x, y, z, a2, len * 0.72f, 0.47f, 0.52f, 0.45f, 0.48f, 30.6f, 31.5f, tone * 0.98f);
            z = fz;
            finger(x, y, z, a3, len * 0.5f, 0.45f, 0.48f, 0.40f, 0.42f, 31.2f, 32, tone * 0.96f);
        }
        // the thumb closes over from the other side
        float t = 0.35f + curl * 0.65f;
        seg(-1.5f, 1.55f, palmZ + 0.2f, 0.62f, 0.50f, 0.30f + 0.75f * t, 2.0f, 0.66f, 0.62f, 0.58f, 0.55f, 29.2f, 30.6f, 0.96f, 1, 1, 2);
        seg(tx, ty, tz, 0.80f, -0.10f - 0.25f * t, 0.05f + 0.35f * t, 1.55f, 0.56f, 0.54f, 0.46f, 0.44f, 30.6f, 32, 1, 1, 1, 2);
    }

    private static float fz;
    private static float tx;
    private static float ty;
    private static float tz;

    private static float finger(float x, float y, float z, float angle, float len, float w0, float h0, float w1, float h1, float r0, float r1, float tone) {
        float dx = (float) Math.cos(angle);
        float dz = (float) Math.sin(angle);
        float column = y + 2;
        seg(x, y, z, dx, 0, dz, len, w0, h0, w1, h1, r0, r1, tone, tone, y - 0.5f, y + 0.5f);
        fz = tz;
        return tx;
    }

    private static void world(Vector3f h, Vector3f to) {
        to.set(O).fma(h.x * PX * size, X).fma(h.y * PX * size, A).fma(h.z * PX * size, N);
    }

    /** A joint-to-joint piece in hand space: start, direction, length, half sizes at both ends, skin rows and columns. */
    private static void seg(float x, float y, float z, float dx, float dy, float dz, float len, float w0, float h0, float w1, float h1,
                            float r0, float r1, float l0, float l1, float c0, float c1) {
        float n = 1 / (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        dx *= n;
        dy *= n;
        dz *= n;
        tx = x + dx * len;
        ty = y + dy * len;
        tz = z + dz * len;
        E1.set(x, y, z);
        world(E1, E2);
        E1.set(tx, ty, tz);
        world(E1, P);
        // sideways: across the knuckles, kept square to the direction
        D.set(X).mul(dx).fma(dy, A).fma(dz, N);
        T.set(A).fma(-D.dot(A), D).normalize();
        columns0 = c0;
        columns1 = c1;
        limb(E2, P, T, w0, h0, w1, h1, r0, r1, l0, l1);
        columns0 = -2;
        columns1 = 2;
    }

    private static float columns0 = -2;
    private static float columns1 = 2;

    private static void limb(Vector3f from, Vector3f to, Vector3f side, float w0, float h0, float w1, float h1, float r0, float r1, float l0, float l1) {
        D.set(to).sub(from).normalize();
        // the palm side
        if (rightNow) {
            side.cross(D, S);
        } else {
            D.cross(side, S);
        }
        float g = grow;
        float px = PX * size;
        for (int e = 0; e < 2; e++) {
            Vector3f c = e == 0 ? from : to;
            float w = ((e == 0 ? w0 : w1) + g) * px;
            float h = ((e == 0 ? h0 : h1) + g) * px;
            float push = (e == 0 ? -g : g) * px * 0.5f;
            for (int k = 0; k < 4; k++) {
                float a = k == 0 || k == 3 ? -1 : 1; // side: pinky, index, index, pinky
                float b = k < 2 ? -1 : 1; // back, back, palm, palm
                int i = (e * 4 + k) * 3;
                C[i] = c.x + side.x * w * a + S.x * h * b + D.x * push;
                C[i + 1] = c.y + side.y * w * a + S.y * h * b + D.y * push;
                C[i + 2] = c.z + side.z * w * a + S.z * h * b + D.z * push;
            }
        }
        float w = slim ? 3 : 4;
        float ca = columns0 + 2;
        float cb = columns1 + 2;
        float back0;
        float back1;
        float palm0;
        float palm1;
        float index0;
        float index1;
        float pinky0;
        float pinky1;
        if (rightNow) {
            back0 = u0 + ca;
            back1 = u0 + cb;
            index0 = u0 + 4;
            index1 = u0 + 4 + w;
            palm0 = u0 + 8 + w - ca;
            palm1 = u0 + 8 + w - cb;
            pinky0 = u0 + 8 + 2 * w;
            pinky1 = u0 + 8 + w;
        } else {
            palm0 = u0 + ca;
            palm1 = u0 + cb;
            index0 = u0 + 4 + w;
            index1 = u0 + 4;
            back0 = u0 + 8 + w - ca;
            back1 = u0 + 8 + w - cb;
            pinky0 = u0 + 8 + w;
            pinky1 = u0 + 8 + 2 * w;
        }
        float a = v0 + r0 - 16;
        float b = v0 + r1 - 16;
        quad(0, 1, 5, 4, back0, back1, a, b, -S.x, -S.y, -S.z, l0, l1);
        quad(1, 2, 6, 5, index0, index1, a, b, side.x, side.y, side.z, l0 * 0.93f, l1 * 0.93f);
        quad(2, 3, 7, 6, palm1, palm0, a, b, S.x, S.y, S.z, l0 * 0.97f, l1 * 0.97f);
        quad(3, 0, 4, 7, pinky1, pinky0, a, b, -side.x, -side.y, -side.z, l0 * 0.86f, l1 * 0.86f);
        // the ends take the skin's own fingertip square
        quad(4, 5, 6, 7, back0, back1, b - 0.9f, b - 0.1f, D.x, D.y, D.z, l1 * 0.95f, l1 * 0.95f);
        quad(1, 0, 3, 2, back1, back0, a + 0.1f, a + 0.9f, -D.x, -D.y, -D.z, l0 * 0.8f, l0 * 0.8f);
    }

    /** Corners p,q at the start row and r,s at the end row. */
    private static void quad(int p, int q, int r, int s, float ua, float ub, float va, float vb, float nx, float ny, float nz, float la, float lb) {
        if (shape.n + 36 > shape.v.length) {
            return;
        }
        if (rightNow) {
            put(p, ua, va, nx, ny, nz, la);
            put(q, ub, va, nx, ny, nz, la);
            put(r, ub, vb, nx, ny, nz, lb);
            put(s, ua, vb, nx, ny, nz, lb);
        } else {
            put(s, ua, vb, nx, ny, nz, lb);
            put(r, ub, vb, nx, ny, nz, lb);
            put(q, ub, va, nx, ny, nz, la);
            put(p, ua, va, nx, ny, nz, la);
        }
    }

    private static void put(int corner, float u, float v, float nx, float ny, float nz, float l) {
        float[] o = shape.v;
        int i = shape.n;
        o[i] = C[corner * 3];
        o[i + 1] = C[corner * 3 + 1];
        o[i + 2] = C[corner * 3 + 2];
        o[i + 3] = u / 64;
        o[i + 4] = v / 64;
        o[i + 5] = nx;
        o[i + 6] = ny;
        o[i + 7] = nz;
        o[i + 8] = Math.min(1, l);
        shape.n = i + 9;
    }

    // ---- weight ------------------------------------------------------------------------------------------------------

    private static final Motion.Spring DIP = new Motion.Spring(0, 130, 12);
    private static final Motion.Spring SWAY = new Motion.Spring(0, 90, 11);
    private static final Motion.Spring NOD = new Motion.Spring(0, 90, 11);
    private static final Motion.Spring PUSH = new Motion.Spring(0, 160, 13);
    private static final Matrix4f TILT = new Matrix4f();
    private static float yaw;
    private static float pitch;
    private static boolean known;
    private static boolean swung;
    private static double fall;
    private static boolean ground = true;

    /** Breath, lag behind the head, a dip on landing and a settle after each blow. */
    public static void carry(PoseStack pose, AvatarRenderState who) {
        LocalPlayer p = Minecraft.getInstance().player;
        pose.translate(0, -Flight.away() * 0.9f, -Flight.away() * 0.25f); // left behind as the view backs out
        if (p == null || Motion.reduced()) {
            return;
        }
        float dt = Math.max(0.001f, Motion.dt());
        float y = p.getViewYRot(1);
        float x = p.getViewXRot(1);
        if (known) {
            float dy = net.minecraft.util.Mth.wrapDegrees(y - yaw) / dt;
            float dx = (x - pitch) / dt;
            SWAY.to(Math.clamp(dy * 0.00016f, -0.07f, 0.07f));
            NOD.to(Math.clamp(dx * 0.00013f, -0.05f, 0.05f));
        }
        yaw = y;
        pitch = x;
        known = true;
        if (!ground && p.onGround() && fall < -0.2) {
            DIP.kick((float) Math.max(-1.6, fall * 1.6));
        }
        ground = p.onGround();
        fall = p.getDeltaMovement().y;
        DIP.to(ground ? 0 : (float) Math.clamp(-fall * 0.05, -0.03, 0.05));
        boolean swinging = who.swingAnimation > 0;
        if (swung && !swinging) {
            PUSH.kick(0.55f);
        }
        swung = swinging;
        PUSH.to(0);
        float t = Motion.time();
        float breath = (float) Math.sin(t * 1.7f) * 0.0045f;
        float run = p.isSprinting() ? 0.02f : 0;
        pose.translate(-SWAY.value + (float) Math.sin(t * 0.9f) * 0.002f, breath + DIP.value + NOD.value - run, PUSH.value * 0.5f + run);
        pose.mulPose(TILT.rotationZYX(SWAY.value * 1.1f, SWAY.value * 0.7f, NOD.value * 0.8f - PUSH.value * 0.6f));
    }
}
