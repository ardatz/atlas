package atlas.world;

import atlas.Atlas;
import atlas.Journey;
import atlas.Motion;
import atlas.Voyage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * The first moments on a server: the view comes out of a portal right behind you, sees you walk on, and glides into
 * your eyes. Only a picture: the real you stands where the server put you and can walk, look and fight at once.
 */
public final class Arrival {
    private static final float STEP = 1.25f;
    private static final float HOLD = 0.05f;
    private static final float END = 2.05f;
    /** Real time after which it is over, however slowly frames come. */
    private static final float LIMIT = 3.0f;

    private static boolean on;
    private static long asked;
    private static long start;
    /** Where it began; the portal stays there when the player already moves. */
    private static Vec3 at;
    private static float yaw;
    /** How far behind there was room for the view, and from that for everything else. */
    private static float room;
    private static float dist;

    private Arrival() {
    }

    private static boolean fits(LocalPlayer p) {
        Minecraft mc = Minecraft.getInstance();
        return p != null && mc.level != null && !Atlas.off() && !Motion.reduced() && Atlas.Set.FLIGHT.on() && p.isAlive() && !p.isSpectator()
                && !p.isPassenger() && !p.isSleeping() && !p.isFallFlying() && mc.getCameraEntity() == p && mc.options.getCameraType().isFirstPerson();
    }

    /** The world is drawn behind the last loading picture: everything stands ready for the first look at it. */
    private static boolean waiting() {
        Minecraft mc = Minecraft.getInstance();
        return Voyage.portal() && mc.gui.screen() instanceof LevelLoadingScreen && fits(mc.player);
    }

    /** The loading picture opens now. */
    public static void go() {
        on = fits(Minecraft.getInstance().player);
        asked = System.nanoTime();
        start = 0;
    }

    private static float time() {
        if (!on) {
            return 0;
        }
        long now = System.nanoTime();
        if (start == 0) {
            start = now;
        }
        return (now - start) / 1.0e9f;
    }

    static boolean here(LivingEntity body) {
        Minecraft mc = Minecraft.getInstance();
        if (on && (body != mc.player || !fits(mc.player) || mc.gui.screen() != null || (System.nanoTime() - asked) / 1.0e9f > LIMIT || time() >= END)) {
            on = false;
        }
        return body == mc.player && (on || waiting());
    }

    /** Places the view; returns how far out of the head it is. */
    static float fly(Flight.Rig cam, LivingEntity body, Vec3 eyes, float lookYaw, float lookPitch, float partial) {
        float t = time();
        float back = 1 - Motion.smooth((t - HOLD) / (END - HOLD));
        float tilt = lookPitch + (13 - lookPitch) * Motion.smooth(back * 1.4f);
        cam.atlas$place(eyes);
        cam.atlas$aim(lookYaw, tilt);
        if (t == 0) {
            room = cam.atlas$reach(4.8f);
            at = body.getPosition(partial);
            yaw = lookYaw;
        }
        dist = room * back;
        dist = dist < 0.02f ? 0 : Math.min(dist, cam.atlas$reach(Math.max(0.05f, dist)));
        cam.atlas$slide(-dist, 0, 0);
        cam.atlas$outside(dist > 0.7f);
        return dist;
    }

    private static boolean gate() {
        return room > 3.4f;
    }

    private static float portal() {
        return room - 1.1f;
    }

    /** The portal, and you on your way out of it. The pose stands at the player's feet. */
    public static void body(AvatarRenderState s, PoseStack pose, SubmitNodeCollector out) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || s.id != mc.player.getId() || !on && !waiting() || at == null || !gate()) {
            return;
        }
        double r = Math.toRadians(yaw);
        float bx = (float) Math.sin(r);
        float bz = -(float) Math.cos(r);
        float t = time();
        float p = portal();
        pose.pushPose();
        pose.translate(at.x - s.x + bx * p, at.y - s.y, at.z - s.z + bz * p);
        pose.mulPose(new org.joml.Matrix4f().rotateY((float) Math.toRadians(180 - yaw)));
        int light = s.lightCoords;
        out.submitCustomGeometry(pose, RenderTypes.entityCutoutCull(TextureAtlas.LOCATION_BLOCKS), (m, b) -> frame(m, b, light));
        out.submitCustomGeometry(pose, RenderTypes.entityTranslucentEmissive(TextureAtlas.LOCATION_BLOCKS), Arrival::surface);
        pose.popPose();
        float left = 1 - Motion.smooth(0.12f + 0.88f * Motion.clamp01(t / STEP));
        if (left > 0) {
            float far = left * p;
            pose.translate(bx * far, 0, bz * far);
            s.walkAnimationPos = -far * 2.6f;
            s.walkAnimationSpeed = Math.max(s.walkAnimationSpeed, 0.75f * Motion.clamp01(left * 4));
        }
    }

    private static void corner(PoseStack.Pose m, VertexConsumer b, float x, float y, float z, float u, float v, int color, int light, float nx, float ny, float nz) {
        b.addVertex(m, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(m, nx, ny, nz);
    }

    /** Two wide and three high inside, the sill level with the ground. */
    private static void frame(PoseStack.Pose m, VertexConsumer b, int light) {
        TextureAtlasSprite stone = atlas.Mats.OBSIDIAN.sprite();
        if (stone == null) {
            return;
        }
        for (int x = -2; x < 2; x++) {
            for (int y = -1; y < 4; y++) {
                if (x == -2 || x == 1 || y == -1 || y == 3) {
                    cube(m, b, x, y, stone, light);
                }
            }
        }
    }

    private static void cube(PoseStack.Pose m, VertexConsumer b, float x, float y, TextureAtlasSprite s, int light) {
        float u0 = s.getU0();
        float u1 = s.getU1();
        float v0 = s.getV0();
        float v1 = s.getV1();
        float z = -0.5f;
        float[][] f = {
                {0, 1, 1, 0, 0, 1, 1, 0, 1, 1, 1, 1, 0, 0, 1}, {1, 1, 0, 1, 0, 0, 0, 0, 0, 0, 1, 0, 0, 0, -1},
                {0, 1, 0, 0, 0, 0, 0, 0, 1, 0, 1, 1, -1, 0, 0}, {1, 1, 1, 1, 0, 1, 1, 0, 0, 1, 1, 0, 1, 0, 0},
                {0, 1, 0, 0, 1, 1, 1, 1, 1, 1, 1, 0, 0, 1, 0}, {0, 0, 1, 0, 0, 0, 1, 0, 0, 1, 0, 1, 0, -1, 0}};
        for (float[] q : f) {
            for (int i = 0; i < 4; i++) {
                corner(m, b, x + q[i * 3], y + q[i * 3 + 1], z + q[i * 3 + 2], i < 2 ? u0 : u1, i == 0 || i == 3 ? v0 : v1, -1, light, q[12], q[13], q[14]);
            }
        }
    }

    private static void surface(PoseStack.Pose m, VertexConsumer b) {
        TextureAtlasSprite s = atlas.Mats.PORTAL.sprite();
        if (s == null) {
            return;
        }
        int full = 0xF000F0;
        int c = 0xB8FFFFFF;
        for (int side = 0; side < 2; side++) {
            float z = side == 0 ? 0.125f : -0.125f;
            for (int x = -1; x < 1; x++) {
                for (int y = 0; y < 3; y++) {
                    float a = side == 0 ? x : x + 1;
                    float e = side == 0 ? x + 1 : x;
                    float n = side == 0 ? 1 : -1;
                    corner(m, b, a, y + 1, z, s.getU0(), s.getV0(), c, full, 0, 0, n);
                    corner(m, b, a, y, z, s.getU0(), s.getV1(), c, full, 0, 0, n);
                    corner(m, b, e, y, z, s.getU1(), s.getV1(), c, full, 0, 0, n);
                    corner(m, b, e, y + 1, z, s.getU1(), s.getV0(), c, full, 0, 0, n);
                }
            }
        }
    }

    /** The shimmer while the view passes through. */
    public static void draw(GuiGraphicsExtractor g) {
        if (on && gate() && start != 0) {
            // dense until the view is through
            float a = 1 - Math.max(0, portal() - dist) / 0.9f;
            Journey.purple(g, g.guiWidth(), g.guiHeight(), 0.62f * Motion.smooth(a));
        }
    }
}
