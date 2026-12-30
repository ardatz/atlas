package atlas.stage;

import atlas.Atlas;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.commands.RenderPassDescriptor;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.renderer.texture.TextureAtlas;
import org.joml.FrustumIntersection;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;

/** Draws the menu world into its own picture: shadows, land, water, sky, then bloom and the lens. */
final class Paint {
    private static final int SHADOW_SIZE = 2048;
    private static final int TARGET = GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_TEXTURE_BINDING;
    private static final int LEVELS = 5;

    private record Target(GpuTexture texture, GpuTextureView view) {
        static Target of(String name, GpuFormat format, int w, int h) {
            GpuTexture t = RenderSystem.getDevice().createTexture(() -> "Atlas " + name, TARGET, format, w, h, 1, 1);
            return new Target(t, RenderSystem.getDevice().createTextureView(t));
        }

        void close() {
            view.close();
            texture.close();
        }
    }

    private Target scene;
    private Target depth;
    private Target shadow;
    private Target result;
    private final Target[] bloom = new Target[LEVELS];
    private int width;
    private int height;
    private int sceneWidth;
    private int sceneHeight;

    private final ByteBuffer uniforms = ByteBuffer.allocateDirect(512).order(ByteOrder.nativeOrder());
    private final Matrix4f identity = new Matrix4f();
    private final Vector4f white = new Vector4f(1, 1, 1, 0);
    private final Vector3f landOffset = new Vector3f(1, 1, 0);
    private final FrustumIntersection frustum = new FrustumIntersection();
    private final Matrix4f cull = new Matrix4f();
    private long shadowKey = Long.MIN_VALUE;

    /** 1 low, 2 medium, 3 high; lowered by itself when frames take too long. */
    private int quality = 3;
    private float slow;

    /** Whether the driver accepted everything the world needs. */
    static boolean possible() {
        for (RenderPipeline p : new RenderPipeline[]{Pipes.SHADOW, Pipes.SOLID, Pipes.WATER, Pipes.SKY, Pipes.PREFILTER,
                Pipes.DOWN, Pipes.UP, Pipes.LOW, Pipes.MEDIUM, Pipes.HIGH}) {
            CompiledRenderPipeline c = RenderSystem.getCompiledPipelineNullable(p);
            if (c == null) {
                return false;
            }
        }
        return true;
    }

    int quality() {
        int set = Atlas.Set.QUALITY.get();
        return set == 0 ? quality : set;
    }

    /** Watches the frame time and steps down when the picture is too heavy for this machine. */
    void judge(float dt) {
        slow = slow * 0.97f + (dt > 0.0215f ? 0.03f : 0.0f);
        if (slow > 0.8f && quality > 1) {
            quality--;
            slow = 0.0f;
        }
    }

    GpuTextureView prepare(int w, int h) {
        float scale = switch (quality()) {
            case 1 -> 0.7f;
            case 2 -> 1.0f;
            default -> 1.35f;
        };
        int sw = Math.max(16, Math.round(w * scale));
        int sh = Math.max(16, Math.round(h * scale));
        if (result == null || w != width || h != height) {
            if (result != null) {
                result.close();
            }
            result = Target.of("menu world", GpuFormat.RGBA8_UNORM, w, h);
            width = w;
            height = h;
        }
        if (scene == null || sw != sceneWidth || sh != sceneHeight) {
            closeScene();
            scene = Target.of("scene", GpuFormat.RGBA16_FLOAT, sw, sh);
            depth = Target.of("scene depth", GpuFormat.D32_FLOAT, sw, sh);
            for (int i = 0; i < LEVELS; i++) {
                bloom[i] = Target.of("bloom", GpuFormat.RGBA16_FLOAT, Math.max(2, sw >> i + 1), Math.max(2, sh >> i + 1));
            }
            sceneWidth = sw;
            sceneHeight = sh;
        }
        if (shadow == null) {
            shadow = Target.of("shadow", GpuFormat.D32_FLOAT, SHADOW_SIZE, SHADOW_SIZE);
        }
        return result.view;
    }

    GpuTextureView picture() {
        return result == null ? null : result.view;
    }

    private void closeScene() {
        if (scene != null) {
            scene.close();
            depth.close();
            for (Target t : bloom) {
                t.close();
            }
            scene = null;
        }
    }

    /** Inside a portal there is no land, and what glides there brings its own textures. */
    void render(View v, Model land, List<Prop> props, TextureAtlas atlas, boolean hole) {
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        v.write(uniforms, sceneHeight);
        GpuBufferSlice stage = encoder.transientMemory().uploadStaging(uniforms, 256, GpuBuffer.USAGE_UNIFORM);
        GpuBufferSlice still = RenderSystem.getDynamicUniforms().writeTransform(identity, white, landOffset, identity);
        for (Prop p : props) {
            p.slice = p.model.ready() && p.build > 0.001f
                    ? RenderSystem.getDynamicUniforms().writeTransform(p.matrix, p.tint, p.offset, identity) : null;
        }
        GpuSampler blocks = hole ? props.getFirst().sampler : atlas.getSampler();
        GpuTextureView texture = hole ? props.getFirst().texture : atlas.getTextureView();
        GpuSampler linear = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        GpuSampler nearest = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);

        if (v.sun > 0.001f) {
            try (RenderPass pass = encoder.createRenderPass(RenderPassDescriptor.builder(() -> "Atlas shadow")
                    .withDepthAttachment(shadow.view, OptionalDouble.of(0.0)).build())) {
                pass.setPipeline(RenderSystem.getCompiledPipeline(Pipes.SHADOW));
                pass.setUniform("AtlasStage", stage);
                pass.setUniform("Sampler0", texture, blocks);
                draw(pass, land, still, v.sunMat, false);
                for (Prop p : props) {
                    if (p.slice != null && p.shadow) {
                        bind(pass, p, texture, blocks);
                        draw(pass, p.model, p.slice, null, false);
                    }
                }
            }
        }
        try (RenderPass pass = encoder.createRenderPass(() -> "Atlas world", scene.view, Optional.empty(), depth.view,
                OptionalDouble.of(0.0))) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(hole ? Pipes.HOLE : Pipes.SKY));
            pass.setUniform("AtlasStage", stage);
            pass.draw(3, 1, 0, 0);
            pass.setPipeline(RenderSystem.getCompiledPipeline(Pipes.SOLID));
            pass.setUniform("AtlasStage", stage);
            pass.setUniform("Sampler0", texture, blocks);
            pass.setUniform("Sampler1", shadow.view, nearest);
            cull.set(v.viewProj).translate(-v.eye.x, -v.eye.y, -v.eye.z);
            draw(pass, land, still, cull, false);
            for (Prop p : props) {
                if (p.slice != null) {
                    bind(pass, p, texture, blocks);
                    draw(pass, p.model, p.slice, null, false);
                }
            }
            pass.setPipeline(RenderSystem.getCompiledPipeline(Pipes.WATER));
            pass.setUniform("AtlasStage", stage);
            pass.setUniform("Sampler0", texture, blocks);
            pass.setUniform("Sampler1", shadow.view, nearest);
            draw(pass, land, still, cull, true);
        }
        filter(encoder, Pipes.PREFILTER, stage, scene.view, bloom[0].view, linear);
        for (int i = 1; i < LEVELS; i++) {
            filter(encoder, Pipes.DOWN, stage, bloom[i - 1].view, bloom[i].view, linear);
        }
        for (int i = LEVELS - 1; i > 0; i--) {
            filter(encoder, Pipes.UP, stage, bloom[i].view, bloom[i - 1].view, linear);
        }
        RenderPipeline lens = quality() == 1 ? Pipes.LOW : quality() == 2 ? Pipes.MEDIUM : Pipes.HIGH;
        try (RenderPass pass = encoder.createRenderPass(() -> "Atlas lens", result.view, Optional.empty())) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(lens));
            pass.setUniform("AtlasStage", stage);
            pass.setUniform("Sampler0", scene.view, linear);
            pass.setUniform("Sampler1", bloom[0].view, linear);
            pass.setUniform("Sampler2", depth.view, nearest);
            pass.draw(3, 1, 0, 0);
        }
    }

    private static void bind(RenderPass pass, Prop p, GpuTextureView texture, GpuSampler sampler) {
        pass.setUniform("Sampler0", p.texture == null ? texture : p.texture, p.texture == null ? sampler : p.sampler);
    }

    private static void filter(CommandEncoder encoder, RenderPipeline pipeline, GpuBufferSlice stage, GpuTextureView from,
                               GpuTextureView to, GpuSampler sampler) {
        try (RenderPass pass = encoder.createRenderPass(() -> "Atlas bloom", to, Optional.empty())) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline));
            pass.setUniform("AtlasStage", stage);
            pass.setUniform("Sampler0", from, sampler);
            pass.draw(3, 1, 0, 0);
        }
    }

    private void draw(RenderPass pass, Model model, GpuBufferSlice transform, Matrix4f culling, boolean water) {
        if (model == null || model.pieces.isEmpty()) {
            return;
        }
        pass.setUniform("DynamicTransforms", transform);
        if (culling != null) {
            frustum.set(culling, false);
        }
        RenderSystem.AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
        for (int i = 0; i < model.pieces.size(); i++) {
            Model.Piece piece = model.pieces.get(i);
            GpuBuffer buffer = water ? piece.water() : piece.solid();
            if (buffer == null) {
                continue;
            }
            Grid.Part b = piece.part();
            if (culling != null && !frustum.testAab(b.x0(), b.y0() - 1, b.z0(), b.x1(), b.y1() + 1, b.z1())) {
                continue;
            }
            int count = water ? piece.waterIndices() : piece.solidIndices();
            pass.setVertexBuffer(0, buffer.slice());
            pass.setIndexBuffer(indices.getBuffer(count), indices.type());
            pass.drawIndexed(count, 1, 0, 0, 0);
        }
    }
}
