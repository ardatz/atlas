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
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;

/**
 * A lantern is not carried on the palm: a hand reaches down from above, closes round the end of a chain, and the lantern
 * hangs from it. Chain and lantern are two pendulums, one on the other, pushed about by whatever the player does.
 */
public final class Lantern {
    /** One pixel of the block, in the hand's space. */
    private static final float PIXEL = 0.0235f;
    /** Chain between the fist and the lantern's own bail, in pixels. */
    private static final int CHAIN = 7;
    /** Where the fist is: beside the picture's middle, never in front of it. */
    private static final Vector3f FIST = new Vector3f(0.78f, 0.17f, -0.88f);
    /** From the fist to the elbow: up, and out over the edge of the picture. */
    private static final Vector3f DOWN = new Vector3f(0.20f, 0.94f, 0.20f).normalize();
    private static final float STEP = 1 / 240.0f;

    private static final Swing[] SWINGS = {new Swing(), new Swing()};
    private static final BlockModelRenderState MODEL = new BlockModelRenderState();
    private static final BlockDisplayContext SHOWN = BlockDisplayContext.create();
    private static final Vector3f AT = new Vector3f();
    private static BlockModelResolver models;

    /** Angles in radians: x to the right, z away from the eye; first the chain, then the lantern under it. */
    private static final class Swing {
        float x, z, vx, vz;
        float lx, lz, lvx, lvz;
        float walk;
        float sideways, ahead, up, yaw, pitch, yawFlow, pitchFlow;
        float lastYaw, lastPitch, lastAttack;
        long frame = -10;
        /** Whether it is on its way in or out; the game also lowers a hand after every blow, and that is only a nod here. */
        boolean moving;
        float travel = 1;

        void still() {
            x = z = vx = vz = lx = lz = lvx = lvz = 0;
        }

        void frame(LocalPlayer player, boolean held, float attack, float equip, int side) {
            long now = Motion.frameId();
            if (now == frame) {
                return;
            }
            boolean fresh = now - frame > 3;
            frame = now;
            if (fresh || !held) {
                moving = true;
            } else if (equip < 0.02f) {
                moving = false;
            }
            travel = fresh ? 1 : Motion.ease(travel, moving ? 1 : 0.07f, 25);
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

    /** Puts the fist in place for this frame: everything after is measured from there. */
    public static Vector3f fist(boolean right, float attack, float equip) {
        int side = right ? 1 : -1;
        float push = (float) Math.sin(Math.sqrt(attack) * Math.PI);
        float gone = equip * equip * (3 - 2 * equip) * SWINGS[right ? 0 : 1].travel;
        return AT.set(side * (FIST.x - 0.16f * push + 0.22f * gone), FIST.y - 0.10f * push + 0.95f * gone, FIST.z - 0.16f * push);
    }

    public static Vector3f way(boolean right, Vector3f into) {
        return into.set(right ? DOWN.x : -DOWN.x, DOWN.y, DOWN.z);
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
        boolean main = right == (player.getMainArm() == HumanoidArm.RIGHT);
        swing.frame(player, (main ? player.getMainHandItem() : player.getOffhandItem()).is(stack.getItem()), attack, equip, side);
        float size = Motion.level() == 2 ? 0.6f : 1;
        float x = bound(swing.x * size);
        float z = bound(swing.z * size);
        float lx = bound(swing.lx * size);
        float lz = bound(swing.lz * size);
        // looking down it hangs a little away from you, looking up a little towards you
        float tilt = Motion.reduced() ? 0 : (float) Math.toRadians(player.getXRot()) * 0.30f;

        pose.pushPose();
        Vector3f at = fist(right, attack, equip);
        pose.translate(at.x, at.y, at.z);
        pose.last().pose().rotateX(tilt + z).rotateZ(x);
        pose.last().normal().rotateX(tilt + z).rotateZ(x);
        pose.last().pose().rotateY(side * 0.45f);
        pose.last().normal().rotateY(side * 0.45f);
        // the rest of the way is bent evenly along the chain; its joints turn with the hand's axes
        float bendX = (lx - x) / CHAIN;
        float bendZ = (lz - z) / CHAIN;
        float cos = (float) Math.cos(side * 0.45f);
        float sin = (float) Math.sin(side * 0.45f);
        BlockState links = chain(block);
        TextureAtlasSprite sprite = mc.getModelManager().getBlockStateModelSet().getParticleMaterial(links).sprite();
        // one pixel above the middle of the fist, so that it closes round the chain
        for (int i = -1; i < CHAIN; i++) {
            if (i >= 0) {
                float rx = bendZ * cos - bendX * sin;
                float rz = bendZ * sin + bendX * cos;
                pose.last().pose().rotateX(rx).rotateZ(rz);
                pose.last().normal().rotateX(rx).rotateZ(rz);
            }
            int row = i + 1;
            out.submitCustomGeometry(pose, RenderTypes.entityCutout(TextureAtlas.LOCATION_BLOCKS), (p, to) -> {
                link(p, to, sprite, row, 0, light);
                link(p, to, sprite, row, 1, light);
            });
            pose.translate(0, i < 0 ? 0 : -PIXEL, 0);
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

    private static float bound(float angle) {
        return 0.85f * (float) Math.tanh(angle / 0.85f);
    }

    /** One pixel of chain: a strip three wide, across one of the two diagonals. */
    private static void link(PoseStack.Pose pose, com.mojang.blaze3d.vertex.VertexConsumer to, TextureAtlasSprite sprite, int row, int plane, int light) {
        float half = 1.5f * PIXEL * 0.7071f;
        float z = plane == 0 ? half : -half;
        float top = row == 0 ? PIXEL : 0;
        float bottom = top - PIXEL;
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
