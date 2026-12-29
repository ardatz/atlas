package atlas.mixin;

import atlas.world.Flight;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public abstract class CameraMixin implements Flight.Rig {
    @Shadow
    private Entity entity;
    @Shadow
    private Vec3 position;
    @Shadow
    private float xRot;
    @Shadow
    private float yRot;
    @Shadow
    private boolean detached;
    @Shadow
    @Final
    private Quaternionf rotation;
    @Shadow
    private int matrixPropertiesDirty;

    @Shadow
    protected abstract void setRotation(float yRot, float xRot);

    @Shadow
    protected abstract void setPosition(Vec3 position);

    @Shadow
    protected abstract void move(float forwards, float up, float right);

    @Shadow
    private float getMaxZoom(float dist) {
        throw new AssertionError();
    }

    @Inject(method = "alignWithEntity", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Camera;detached:Z", opcode = org.objectweb.asm.Opcodes.PUTFIELD))
    private void atlas$eyes(float partial, CallbackInfo ci) {
        Flight.eyes(this.position, this.yRot, this.xRot);
    }

    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void atlas$fly(float partial, CallbackInfo ci) {
        LivingEntity body = this.entity instanceof LivingEntity l ? l : null;
        float reach = 4;
        if (body != null) {
            reach = (float) body.getAttributeValue(Attributes.CAMERA_DISTANCE) * body.getScale();
            if (body.isPassenger() && body.getVehicle() instanceof LivingEntity mount) {
                reach = Math.max(reach, (float) mount.getAttributeValue(Attributes.CAMERA_DISTANCE) * mount.getScale());
            }
        }
        Flight.fly(this, body, reach, partial);
        Flight.lean(this, body);
    }

    @Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
    private void atlas$swell(float partial, CallbackInfoReturnable<Float> cir) {
        if (!Flight.settled()) {
            cir.setReturnValue(cir.getReturnValueF() * Flight.swell());
        }
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void atlas$first(CameraRenderState state, DeltaTracker delta, CallbackInfo ci) {
        if (!Flight.settled()) {
            state.isFirstPerson = Flight.handsVisible(state.isFirstPerson);
        }
    }

    @Override
    public void atlas$aim(float yaw, float pitch) {
        this.setRotation(yaw, pitch);
    }

    @Override
    public Vec3 atlas$at() {
        return this.position;
    }

    @Override
    public void atlas$place(Vec3 at) {
        this.setPosition(at);
    }

    @Override
    public void atlas$slide(float forward, float up, float right) {
        this.move(forward, up, right);
    }

    @Override
    public float atlas$reach(float want) {
        return this.getMaxZoom(want);
    }

    @Override
    public void atlas$outside(boolean outside) {
        this.detached = outside;
    }

    @Override
    public void atlas$roll(float radians) {
        this.rotation.rotateZ(radians);
        this.matrixPropertiesDirty |= 3;
    }
}
