package atlas.world;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The arm a shield is worn on: the fist closes round the shield's own handle, the forearm runs along the inner side
 * through two leather loops, and the elbow bends to wherever the shield is held.
 */
final class ShieldArm {
    private static final Identifier LEATHER = Identifier.fromNamespaceAndPath("atlas", "textures/entity/strap.png");

    /** The surfaces of one hand for this frame; each hand keeps its own, as they are drawn later. */
    private static final class Shape {
        final float[] v = new float[12 * 4 * 8];
        int n;
    }

    private static final Shape[] SKIN = {new Shape(), new Shape()};
    private static final Shape[] SLEEVE = {new Shape(), new Shape()};
    private static final Shape[] STRAPS = {new Shape(), new Shape()};

    private static final Vector3f OUT = new Vector3f();
    private static final Vector3f UP = new Vector3f();
    private static final Vector3f IN = new Vector3f();
    private static final Vector3f HAND = new Vector3f();
    private static final Vector3f ELBOW = new Vector3f();
    private static final Vector3f FORE = new Vector3f();
    private static final Vector3f UPPER = new Vector3f();
    private static final Vector3f WIDE = new Vector3f();
    private static final Vector3f DEEP = new Vector3f();
    private static final Vector3f AT = new Vector3f();
    private static final Vector3f MIDDLE = new Vector3f();
    private static final Vector3f N = new Vector3f();
    private static final Vector3f E1 = new Vector3f();
    private static final Vector3f E2 = new Vector3f();
    private static final Vector3f[] C = new Vector3f[8];

    static {
        for (int i = 0; i < 8; i++) {
            C[i] = new Vector3f();
        }
    }

    private ShieldArm() {
    }

    /** @param shield from the shield's own model, sixteen pixels to a unit, to the space of the hands */
    static void draw(PoseStack.Pose base, Matrix4f shield, boolean right, SubmitNodeCollector out, int light, AvatarRenderState who) {
        int hand = right ? 0 : 1;
        int side = right ? 1 : -1;
        shield.transformDirection(1, 0, 0, OUT);
        float px = OUT.length() / 16;
        OUT.normalize();
        if (OUT.x * side < 0) {
            OUT.negate();
        }
        shield.transformDirection(0, 1, 0, UP).normalize();
        if (UP.y < 0) {
            UP.negate();
        }
        shield.transformDirection(0, 0, 1, IN).normalize();
        // the handle stands six pixels off the plate; the fist fills the middle of it
        shield.transformPosition(0, 0, 1.6f / 16, HAND);
        FORE.set(OUT).fma(-0.42f, UP).normalize();
        HAND.fma(-2.0f * px, FORE);
        ELBOW.set(HAND).fma(9.5f * px, FORE);
        // the shoulder is below the picture, beside the head
        UPPER.set(side * 0.95f, -1.35f, -0.35f).sub(ELBOW).normalize();

        float w = who.skin.model() == PlayerModelType.SLIM ? 3 : 4;
        float u = right ? 40 : 32;
        float v = right ? 16 : 48;
        RenderType cloth = RenderTypes.entityTranslucent(who.skin.body().texturePath());
        Shape skin = SKIN[hand];
        skin.n = 0;
        limb(skin, u, v, w, px, 0);
        send(base, out, light, skin, cloth);
        if (right ? who.showRightSleeve : who.showLeftSleeve) {
            Shape sleeve = SLEEVE[hand];
            sleeve.n = 0;
            limb(sleeve, right ? u : u + 16, right ? v + 16 : v, w, px, 0.25f);
            send(base, out, light, sleeve, cloth);
        }
        Shape straps = STRAPS[hand];
        straps.n = 0;
        frame(FORE);
        for (int i = 0; i < 2; i++) {
            // from the plate up and over the arm
            AT.set(HAND).fma((i == 0 ? 4.2f : 6.4f) * px, FORE).fma(-0.15f * px, DEEP);
            box(AT, FORE, 1.5f * px, (w / 2 + 0.55f) * px, 2.6f * px);
            face(straps, 4, 5, 7, 6, 0, 16, 0, 16, 16);
            face(straps, 2, 3, 7, 6, 0, 16, 0, 16, 16);
            face(straps, 0, 1, 5, 4, 0, 16, 0, 16, 16);
            face(straps, 1, 3, 7, 5, 0, 2, 0, 16, 16);
            face(straps, 0, 2, 6, 4, 0, 2, 0, 16, 16);
        }
        send(base, out, light, straps, RenderTypes.entitySolid(LEATHER));
    }

    /** Across and through a limb running along the given direction, squared to the shield. */
    private static void frame(Vector3f along) {
        DEEP.set(IN).fma(-IN.dot(along), along).normalize();
        along.cross(DEEP, WIDE);
        if (WIDE.dot(UP) < 0) {
            WIDE.negate();
        }
    }

    private static void limb(Shape s, float u, float v, float w, float px, float grow) {
        frame(FORE);
        AT.set(HAND).fma(-grow * px, FORE);
        box(AT, FORE, (9.5f + 2 * grow) * px, (w / 2 + grow) * px, (2 + grow) * px);
        skin(s, u, v, w, 32, 22.5f, true);
        // starts inside the forearm, so the joint stays closed however far it bends
        frame(UPPER);
        AT.set(ELBOW).fma((-1.9f - grow) * px, UPPER);
        box(AT, UPPER, (12 + 2 * grow) * px, (w / 2 + grow * 1.1f) * px, (2 + grow * 1.1f) * px);
        skin(s, u, v, w, 26, 20, false);
    }

    /** Corners: bit 0 along, bit 1 up, bit 2 towards the player. */
    private static void box(Vector3f from, Vector3f along, float length, float wide, float deep) {
        for (int i = 0; i < 8; i++) {
            C[i].set(from).fma((i & 1) * length, along).fma((i & 2) == 0 ? -wide : wide, WIDE).fma((i & 4) == 0 ? -deep : deep, DEEP);
        }
    }

    private static void skin(Shape s, float u, float v, float w, float near, float far, boolean fist) {
        float v0 = v + near - 16;
        float v1 = v + far - 16;
        face(s, 4, 5, 7, 6, u + 4, u + 4 + w, v0, v1, 64);
        face(s, 0, 1, 3, 2, u + 8 + w, u + 8 + 2 * w, v0, v1, 64);
        face(s, 2, 3, 7, 6, u, u + 4, v0, v1, 64);
        face(s, 0, 1, 5, 4, u + 4 + w, u + 8 + w, v0, v1, 64);
        if (fist) {
            face(s, 0, 4, 6, 2, u + 4 + w, u + 4 + 2 * w, v, v + 4, 64);
        }
        face(s, 1, 3, 7, 5, u + 4, u + 8, v1 - 1, v1, 64);
    }

    /** a to b runs along v, b to c along u; turned outwards whichever way the corners happen to run. */
    private static void face(Shape s, int a, int b, int c, int d, float u0, float u1, float v0, float v1, float size) {
        E1.set(C[b]).sub(C[a]);
        E2.set(C[d]).sub(C[a]);
        E1.cross(E2, N).normalize();
        MIDDLE.set(C[0]).add(C[7]).mul(0.5f);
        if (E1.set(C[a]).add(C[c]).mul(0.5f).sub(MIDDLE).dot(N) < 0) {
            N.negate();
            put(s, d, u1 / size, v0 / size);
            put(s, c, u1 / size, v1 / size);
            put(s, b, u0 / size, v1 / size);
            put(s, a, u0 / size, v0 / size);
        } else {
            put(s, a, u0 / size, v0 / size);
            put(s, b, u0 / size, v1 / size);
            put(s, c, u1 / size, v1 / size);
            put(s, d, u1 / size, v0 / size);
        }
    }

    private static void put(Shape s, int corner, float u, float v) {
        if (s.n + 8 > s.v.length) {
            return;
        }
        float[] o = s.v;
        int i = s.n;
        o[i] = C[corner].x;
        o[i + 1] = C[corner].y;
        o[i + 2] = C[corner].z;
        o[i + 3] = u;
        o[i + 4] = v;
        o[i + 5] = N.x;
        o[i + 6] = N.y;
        o[i + 7] = N.z;
        s.n = i + 8;
    }

    private static void send(PoseStack.Pose base, SubmitNodeCollector out, int light, Shape s, RenderType type) {
        PoseStack stack = new PoseStack();
        stack.last().set(base);
        out.submitCustomGeometry(stack, type, (pose, buffer) -> write(pose, buffer, s, light));
    }

    private static void write(PoseStack.Pose pose, VertexConsumer b, Shape s, int light) {
        float[] v = s.v;
        for (int i = 0; i < s.n; i += 8) {
            b.addVertex(pose, v[i], v[i + 1], v[i + 2]).setColor(-1).setUv(v[i + 3], v[i + 4]).setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(light).setNormal(pose, v[i + 5], v[i + 6], v[i + 7]);
        }
    }
}
