package atlas.stage;

import atlas.Motion;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import org.joml.Matrix4f;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.function.Supplier;

/** The player, with their own skin, sitting by the fire. Six boxes that breathe and look around. */
final class Guy {
    private static final int HEAD = 0;
    private static Prop[] parts;
    private static boolean slim;
    private static Supplier<PlayerSkin> skin;
    private static float yaw;
    private static float pitch;

    private Guy() {
    }

    private static void quad(ByteBuffer b, float[] p, float u0, float v0, float u1, float v1, int face) {
        for (int i = 0; i < 4; i++) {
            float u = i < 2 ? u0 : u1;
            float v = i == 0 || i == 3 ? v0 : v1;
            b.putFloat(p[i * 3]).putFloat(p[i * 3 + 1]).putFloat(p[i * 3 + 2]).putFloat(u / 64).putFloat(v / 64);
            b.put((byte) -1).put((byte) -1).put((byte) -1).put((byte) -1);
            b.put((byte) 60).put((byte) -1).put((byte) -1).put((byte) face);
        }
    }

    /** A box as skins have them, in sixteenths of a block; x to the player's left. */
    private static void box(ByteBuffer b, float x0, float y0, float z0, float w, float h, float d, int u, int v, float grow) {
        float ax = (x0 - grow) / 16;
        float ay = (y0 - grow) / 16;
        float az = (z0 - grow) / 16;
        float bx = (x0 + w + grow) / 16;
        float by = (y0 + h + grow) / 16;
        float bz = (z0 + d + grow) / 16;
        // +z is where the player looks
        quad(b, new float[]{ax, by, bz, ax, ay, bz, bx, ay, bz, bx, by, bz}, u + d, v + d, u + d + w, v + d + h, 3);
        quad(b, new float[]{bx, by, az, bx, ay, az, ax, ay, az, ax, by, az}, u + d + w + d, v + d, u + d + w + d + w, v + d + h, 2);
        quad(b, new float[]{ax, by, az, ax, ay, az, ax, ay, bz, ax, by, bz}, u, v + d, u + d, v + d + h, 4);
        quad(b, new float[]{bx, by, bz, bx, ay, bz, bx, ay, az, bx, by, az}, u + d + w, v + d, u + d + w + d, v + d + h, 5);
        quad(b, new float[]{ax, by, az, ax, by, bz, bx, by, bz, bx, by, az}, u + d, v, u + d + w, v + d, 0);
        quad(b, new float[]{ax, ay, bz, ax, ay, az, bx, ay, az, bx, ay, bz}, u + d + w, v, u + d + w + w, v + d, 1);
    }

    private static Prop part(float x, float y, float z, float w, float h, float d, int u, int v, int u2, int v2, float grow) {
        ByteBuffer b = ByteBuffer.allocateDirect(Grid.VERTEX_BYTES * 48).order(ByteOrder.nativeOrder());
        box(b, x, y, z, w, h, d, u, v, 0);
        box(b, x, y, z, w, h, d, u2, v2, grow);
        return new Prop(Model.of(b.flip()));
    }

    /** Has the six boxes ready; returns the skin, or null while there is none. */
    private static GpuTextureView skin() {
        Minecraft mc = Minecraft.getInstance();
        if (skin == null) {
            skin = mc.getSkinManager().createLookup(mc.getGameProfile(), false);
        }
        PlayerSkin s = skin.get();
        boolean thin = s.model() == PlayerModelType.SLIM;
        if (parts == null || thin != slim) {
            slim = thin;
            int a = thin ? 3 : 4;
            parts = new Prop[]{
                    part(-4, 0, -4, 8, 8, 8, 0, 0, 32, 0, 0.5f),
                    part(-4, 0, -2, 8, 12, 4, 16, 16, 16, 32, 0.25f),
                    part(-a + 1, -10, -2, a, 12, 4, 40, 16, 40, 32, 0.25f),
                    part(-1, -10, -2, a, 12, 4, 32, 48, 48, 48, 0.25f),
                    part(-2, -12, -2, 4, 12, 4, 0, 16, 0, 32, 0.25f),
                    part(-2, -12, -2, 4, 12, 4, 16, 48, 0, 48, 0.25f)};
        }
        AbstractTexture t = mc.getTextureManager().getTexture(s.body().texturePath());
        GpuTextureView view;
        try {
            view = t.getTextureView();
        } catch (IllegalStateException e) {
            return null;
        }
        return view;
    }

    private static void show(GpuTextureView view) {
        for (Prop p : parts) {
            p.texture = view;
            p.sampler = RenderSystem.getSamplerCache().getClampToEdge(com.mojang.renderpearl.api.textures.FilterMode.NEAREST);
            Stage.add(p);
        }
    }

    /** Hangs head, arms and legs on the body: angles forward and, for the arms, away from the side. */
    private static void pose(Matrix4f root, float chestX, float headX, float headY, float arm, float armOut, float leg, float legOut) {
        parts[1].matrix.set(root).translate(0, 0.75f, 0).rotateX(chestX);
        Matrix4f chest = new Matrix4f(parts[1].matrix);
        parts[HEAD].matrix.set(chest).translate(0, 0.75f, 0).rotateY(headY).rotateX(headX);
        parts[2].matrix.set(chest).translate(-0.3125f, 0.625f, 0).rotateZ(-armOut).rotateX(arm);
        parts[3].matrix.set(chest).translate(0.3125f, 0.625f, 0).rotateZ(armOut).rotateX(-arm);
        parts[4].matrix.set(root).translate(-0.12f, 0.75f, 0).rotateZ(-legOut).rotateX(-leg);
        parts[5].matrix.set(root).translate(0.12f, 0.75f, 0).rotateZ(legOut).rotateX(leg);
    }

    static void walk(float x, float y, float z, float phase, float size) {
        GpuTextureView view = skin();
        if (view == null) {
            return;
        }
        float swing = (float) Math.sin(phase);
        Matrix4f root = new Matrix4f().translation(x, y + Math.abs((float) Math.cos(phase)) * 0.04f, z).rotateY((float) Math.PI).scale(0.9375f * size);
        pose(root, 0.05f, -0.12f, 0, swing * 0.75f, 0.05f, swing * 0.85f, 0);
        show(view);
    }

    static void glide(float x, float y, float z, float lean) {
        GpuTextureView view = skin();
        if (view == null) {
            return;
        }
        float w = Motion.wave();
        float i = Motion.idle();
        Matrix4f root = new Matrix4f().translation(x, y, z).translate(0, 0.9f, 0).rotateZ(-lean).rotateY((float) Math.PI).rotateX(0.62f + 0.05f * (float) Math.sin(w * 0.9f) * i)
                .scale(0.9375f).translate(0, -0.96f, 0);
        pose(root, 0.10f, -0.55f, 0.22f * (float) Math.sin(w * 0.45f) * i, 0, 0, 0, 0);
        Matrix4f chest = new Matrix4f(parts[1].matrix);
        float a = 0.10f * (float) Math.sin(w * 1.3f) * i;
        float b = 0.12f * (float) Math.sin(w * 1.1f + 2) * i;
        parts[2].matrix.set(chest).translate(-0.3125f, 0.625f, 0).rotateZ(-0.62f - a).rotateX(0.42f + b);
        parts[3].matrix.set(chest).translate(0.3125f, 0.625f, 0).rotateZ(0.62f + b).rotateX(0.36f - a);
        parts[4].matrix.set(root).translate(-0.12f, 0.75f, 0).rotateZ(-0.09f).rotateX(0.26f + b * 1.4f);
        parts[5].matrix.set(root).translate(0.12f, 0.75f, 0).rotateZ(0.09f).rotateX(0.10f - b * 1.4f);
        show(view);
    }

    static void draw(float x, float y, float z, float turn, float mouseX, float mouseY) {
        GpuTextureView view = skin();
        if (view == null) {
            return;
        }
        float time = Motion.wave();
        float breath = (float) Math.sin(time * 1.6f) * 0.012f * Motion.idle();
        float[] at = new float[3];
        float lookYaw = 0;
        float lookPitch = 0;
        if (Stage.project(x, y + 1.2f, z, at)) {
            lookYaw = (float) Math.atan((mouseX - at[0]) / 130.0f);
            lookPitch = (float) Math.atan((mouseY - at[1]) / 150.0f);
        }
        yaw = Motion.ease(yaw, lookYaw, 5);
        pitch = Motion.ease(pitch, lookPitch, 5);
        float k = 0.9375f;
        Matrix4f root = new Matrix4f().translation(x, y, z).rotateY(turn).scale(k);
        float hip = 0.56f;
        parts[1].matrix.set(root).translate(0, hip, 0).rotateX(0.40f + breath);
        Matrix4f chest = new Matrix4f(parts[1].matrix);
        parts[HEAD].matrix.set(chest).translate(0, 0.75f, 0).rotateX(-0.36f).rotateY(yaw * 0.9f).rotateX(pitch * 0.7f);
        parts[2].matrix.set(chest).translate(-0.3125f, 0.625f, 0).rotateX(-1.05f + breath * 2).rotateY(-0.18f);
        parts[3].matrix.set(chest).translate(0.3125f, 0.625f, 0).rotateX(-1.15f - breath * 2).rotateY(0.22f);
        parts[4].matrix.set(root).translate(-0.13f, hip + 0.05f, 0).rotateY(-0.20f).rotateX(-1.12f);
        parts[5].matrix.set(root).translate(0.13f, hip + 0.05f, 0).rotateY(0.24f).rotateX(-1.02f);
        show(view);
    }
}
