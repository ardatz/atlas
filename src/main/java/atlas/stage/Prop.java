package atlas.stage;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** One thing in the menu world that moves by itself. */
public final class Prop {
    final Model model;
    public final Matrix4f matrix = new Matrix4f();
    /** Colour the light is multiplied with; the last number makes it shine by itself. */
    public final Vector4f tint = new Vector4f(1, 1, 1, 0);
    final Vector3f offset = new Vector3f(1, 0, 0);
    /** How many of its blocks have arrived, 0 to 1. */
    public float build = 1.0f;
    public boolean shadow = true;
    GpuBufferSlice slice;
    /** Instead of the block textures. */
    com.mojang.renderpearl.api.textures.GpuTextureView texture;
    com.mojang.renderpearl.api.textures.GpuSampler sampler;

    Prop(Model model) {
        this.model = model;
    }

    public boolean ready() {
        return model.ready();
    }

    Prop done() {
        offset.x = build;
        return this;
    }
}
