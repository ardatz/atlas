package atlas.world;

import atlas.Motion;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A lantern is not carried on the palm: the usual hand is held up a little and closes round the end of a chain, and the lantern
 * hangs from it. Chain and lantern are two pendulums, one on the other, pushed about by whatever the player does.
 */
public final class Lantern {
    /** One pixel of the block, in the hand's space. */
    private static final float PIXEL = 0.0215f;
    /** Chain between the fist and the lantern's own bail, in pixels. */
    private static final int CHAIN = 5;
    /** Where that chain hangs, beside the fist and a little nearer, and how much more of it leads into the fist. */
    private static final float OUT = 0.225f;
    private static final float NEAR = 0.04f;
    private static final int HELD = 6;
    private static final Quaternionf SLOPE = new Quaternionf();
    private static final float STEP = 1 / 240.0f;

    private static final Swing[] SWINGS = {new Swing(), new Swing()};
    private static final BlockModelRenderState MODEL = new BlockModelRenderState();
    private static final BlockDisplayContext SHOWN = BlockDisplayContext.create();
    private static BlockModelResolver models;

    /** Angles in radians: x to the right, z away from the eye; first the chain, then the lantern under it. */
    private static final class Swing {
        float x, z, vx, vz;
        float lx, lz, lvx, lvz;
        float walk;
        float sideways, ahead, up, yaw, pitch, yawFlow, pitchFlow;
        float lastYaw, lastPitch, lastAttack;
        long frame = -10;

        void still() {
            x = z = vx = vz = lx = lz = lvx = lvz = 0;
        }

        void frame(LocalPlayer player, float attack, int side) {
            long now = Motion.frameId();
            if (now == frame) {
                return;
            }
            boolean fresh = now - frame > 3;
            frame = now;
            float dt = Motion.dt();
            float yaw = player.getYRot();
            float pitch = player.getXRot();
            double vxWorld = (player.getX() - player.xo) * 20;
            double vzWorld = (player.getZ() - player.zo) * 20;
            float vy = (float) ((player.getY() - player.yo) * 20);
            double sin = Math.sin(Math.toRadians(yaw));
            double cos = Math.cos(Math.toRadians(yaw));
            float right = (float) (-vxWorld * cos - vzWorld * sin);
            float front = (float) (-vxWorld * sin + vzWorld * cos);
            if (fresh || Motion.reduced()) {
                still();
                sideways = right;
                ahead = front;
                up = vy;
                this.yaw = this.pitch = yawFlow = pitchFlow = 0;
                lastYaw = yaw;
                lastPitch = pitch;
                lastAttack = attack;
                return;
            }
            if (dt <= 0 || Minecraft.getInstance().isPaused()) {
                lastYaw = yaw;
                lastPitch = pitch;
                return;
            }
            // the hand starts, stops and turns; what hangs from it stays behind
            float follow = 1 - (float) Math.exp(-dt / 0.05f);
            float dRight = (Math.clamp(right, -14, 14) - sideways) * follow;
            float dFront = (Math.clamp(front, -14, 14) - ahead) * follow;
            float dUp = (Math.clamp(vy, -14, 14) - up) * follow;
            sideways += dRight;
            ahead += dFront;
            up += dUp;
            // a mouse moves in steps, often fewer than there are frames: evened out first, limited after
            yawFlow += ((float) Math.toRadians(yaw - lastYaw) / dt - yawFlow) * follow;
            pitchFlow += ((float) Math.toRadians(pitch - lastPitch) / dt - pitchFlow) * follow;
            lastYaw = yaw;
            lastPitch = pitch;
            float dYaw = Math.clamp(yawFlow, -8, 8) - this.yaw;
            float dPitch = Math.clamp(pitchFlow, -8, 8) - this.pitch;
            this.yaw += dYaw;
            this.pitch += dPitch;
            vx -= dRight * 0.50f + dYaw * 0.48f;
            vz -= dFront * 0.45f - dPitch * 0.30f;
            vz += dUp * 0.16f;
            vx += dUp * 0.10f * side;
            if (attack > 0 && (lastAttack <= 0 || attack < lastAttack)) {
                vz -= 2.6f;
                vx += side * 0.8f;
            }
            lastAttack = attack;

            float speed = Math.min(8, (float) Math.sqrt(sideways * sideways + ahead * ahead));
            float steps = player.onGround() ? speed : speed * 0.15f;
            int n = Math.max(1, (int) Math.ceil(dt / STEP));
            float h = dt / n;
            for (int i = 0; i < n; i++) {
                if (speed > 0.2f) {
                    walk += (5.0f + 0.4f * speed) * h;
                }
                float ax = -40 * x - 45 * x * x * x - 2.4f * vx + 0.62f * steps * (float) Math.sin(walk) - 1.2f * this.yaw;
                float az = -40 * z - 45 * z * z * z - 2.4f * vz + 0.60f * steps * (float) Math.sin(walk * 0.93f + 1.1f) - 0.5f * ahead;
                vx += ax * h;
                vz += az * h;
                x += vx * h;
                z += vz * h;
                lvx += ((x - lx) * 150 - lvx * 9) * h;
                lvz += ((z - lz) * 150 - lvz * 9) * h;
                lx += lvx * h;
                lz += lvz * h;
            }
            walk %= (float) (Math.PI * 200);
        }
    }

    private Lantern() {
    }

    public static boolean is(ItemStack stack) {
        return Hands.on() && stack.getItem() instanceof BlockItem item && item.getBlock() instanceof LanternBlock;
    }

    /** Draws chain and lantern below the fist. The pose is the one the arm lives in. */
    public static void hang(PoseStack pose, SubmitNodeCollector out, ItemStack stack, boolean right, float attack, float equip, int light) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }
        Block block = ((BlockItem) stack.getItem()).getBlock();
        int side = right ? 1 : -1;
        Swing swing = SWINGS[right ? 0 : 1];
        swing.frame(player, attack, side);
        float size = Motion.level() == 2 ? 0.6f : 1;
        float x = beside(swing.x * size, side);
        float z = bound(swing.z * size);
        float lx = beside(swing.lx * size, side);
        float lz = bound(swing.lz * size);
        // looking down it hangs a little away from you, looking up a little towards you
        float tilt = Motion.reduced() ? 0 : (float) Math.toRadians(player.getXRot()) * 0.30f;

        pose.pushPose();
        Vector3f at = Hands.raise(right, attack, equip);
        pose.translate(at.x, at.y, at.z);
        BlockState links = chain(block);
        TextureAtlasSprite sprite = mc.getModelManager().getBlockStateModelSet().getParticleMaterial(links).sprite();
        // out of the fist on the thumb's side, a few links that slope down to where the rest hangs clear of the arm
        pose.pushPose();
        pose.translate(-side * OUT, 0, NEAR);
        pose.last().rotate(SLOPE.rotationZ(-side * 1.05f));
        for (int i = 1; i <= HELD; i++) {
            int row = 16 - i;
            pose.translate(0, PIXEL, 0);
            links(pose, out, sprite, row, light);
        }
        pose.popPose();
        pose.translate(-side * OUT, 0, NEAR);
        pose.last().pose().rotateX(tilt + z).rotateZ(x);
        pose.last().normal().rotateX(tilt + z).rotateZ(x);
        pose.last().pose().rotateY(side * 0.45f);
        pose.last().normal().rotateY(side * 0.45f);
        // the rest of the way is bent evenly along the chain; its joints turn with the hand's axes
        float bendX = (lx - x) / CHAIN;
        float bendZ = (lz - z) / CHAIN;
        float cos = (float) Math.cos(side * 0.45f);
        float sin = (float) Math.sin(side * 0.45f);
        for (int i = 0; i < CHAIN; i++) {
            float rx = bendZ * cos - bendX * sin;
            float rz = bendZ * sin + bendX * cos;
            pose.last().pose().rotateX(rx).rotateZ(rz);
            pose.last().normal().rotateX(rx).rotateZ(rz);
            links(pose, out, sprite, i, light);
            pose.translate(0, -PIXEL, 0);
        }
        if (models == null) {
            models = new BlockModelResolver(mc.getModelManager());
        }
        BlockState hanging = block.defaultBlockState();
        models.update(MODEL, hanging.setValue(LanternBlock.HANGING, true), SHOWN);
        pose.scale(PIXEL * 16, PIXEL * 16, PIXEL * 16);
        pose.translate(-0.5f, -1, -0.5f);
        MODEL.submit(pose, out, light, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }

    /** The arm is on one side of it: that way it goes only until they touch. */
    private static float beside(float angle, int side) {
        return angle * side > 0 ? 0.12f * (float) Math.tanh(angle / 0.12f) : bound(angle);
    }

    private static float bound(float angle) {
        return 0.85f * (float) Math.tanh(angle / 0.85f);
    }

    private static void links(PoseStack pose, SubmitNodeCollector out, TextureAtlasSprite sprite, int row, int light) {
        out.submitCustomGeometry(pose, RenderTypes.entityCutout(TextureAtlas.LOCATION_BLOCKS), (p, to) -> {
            link(p, to, sprite, row, 0, light);
            link(p, to, sprite, row, 1, light);
        });
    }

    /** One pixel of chain: a strip three wide, across one of the two diagonals. */
    private static void link(PoseStack.Pose pose, com.mojang.blaze3d.vertex.VertexConsumer to, TextureAtlasSprite sprite, int row, int plane, int light) {
        float half = 1.5f * PIXEL * 0.7071f;
        float z = plane == 0 ? half : -half;
        float top = 0;
        float bottom = -PIXEL;
        float u0 = sprite.getU(plane * 3 / 16.0f);
        float u1 = sprite.getU((plane * 3 + 3) / 16.0f);
        float v0 = sprite.getV(row / 16.0f);
        float v1 = sprite.getV((row + 1) / 16.0f);
        to.addVertex(pose, -half, top, -z).setColor(-1).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0);
        to.addVertex(pose, -half, bottom, -z).setColor(-1).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0);
        to.addVertex(pose, half, bottom, z).setColor(-1).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0);
        to.addVertex(pose, half, top, z).setColor(-1).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0);
    }

    private static Block chainOf;
    private static BlockState chain;

    /** The chain that goes with it: a copper lantern hangs from copper, as green as itself. */
    private static BlockState chain(Block lantern) {
        if (chainOf != lantern) {
            chainOf = lantern;
            Identifier id = BuiltInRegistries.BLOCK.getKey(lantern);
            chain = BuiltInRegistries.BLOCK.getOptional(Identifier.fromNamespaceAndPath(id.getNamespace(), id.getPath().replace("lantern", "chain")))
                    .orElse(Blocks.IRON_CHAIN).defaultBlockState();
        }
        return chain;
    }
}
