package atlas.stage;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

import java.util.Optional;

/**
 * The render pipelines of the menu world. They are registered as optional ones: the game compiles them together with
 * its own while resources load, and a graphics driver that refuses one leaves the menus with a painted sky instead.
 */
public final class Pipes {
    static final VertexFormat FORMAT = VertexFormat.builder(0)
            .addAttribute("Position", GpuFormat.RGB32_FLOAT)
            .addAttribute("UV0", GpuFormat.RG32_FLOAT)
            .addAttribute("Color", GpuFormat.RGBA8_UNORM)
            .addAttribute("Light", GpuFormat.RGBA8_UNORM)
            .build();
    private static final BindGroupLayout STAGE = BindGroupLayout.builder()
            .withUniform("AtlasStage", UniformType.UNIFORM_BUFFER).build();
    private static final GpuFormat HDR = GpuFormat.RGBA16_FLOAT;

    static final RenderPipeline SHADOW = register(world("stage_shadow").withShaderDefine("SHADOW")
            .withFragmentShader(id("core/stage_shadow"))
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, true, -1.5f, -2.0f)).build());
    static final RenderPipeline SOLID = register(world("stage_solid")
            .withFragmentShader(id("core/stage"))
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER1)
            .withColorTargetState(new ColorTargetState(Optional.empty(), HDR, 15))
            .withDepthStencilState(DepthStencilState.DEFAULT).build());
    static final RenderPipeline WATER = register(world("stage_water")
            .withFragmentShader(id("core/stage"))
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER1)
            .withColorTargetState(new ColorTargetState(Optional.of(BlendFunction.TRANSLUCENT), HDR, 15))
            .withDepthStencilState(DepthStencilState.DEFAULT).build());
    static final RenderPipeline SKY = register(screen("stage_sky", "core/stage_sky")
            .withColorTargetState(new ColorTargetState(Optional.empty(), HDR, 15))
            .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false)).build());
    static final RenderPipeline HOLE = register(screen("stage_hole", "core/stage_hole")
            .withColorTargetState(new ColorTargetState(Optional.empty(), HDR, 15))
            .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false)).build());
    static final RenderPipeline PREFILTER = register(post("stage_prefilter", "PREFILTER", false));
    static final RenderPipeline DOWN = register(post("stage_down", "DOWN", false));
    static final RenderPipeline UP = register(post("stage_up", "UP", true));
    static final RenderPipeline LOW = register(composite("low", 0, 0));
    static final RenderPipeline MEDIUM = register(composite("medium", 10, 12));
    static final RenderPipeline HIGH = register(composite("high", 26, 28));

    private Pipes() {
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("atlas", path);
    }

    private static RenderPipeline register(RenderPipeline p) {
        return RenderPipelines.registerOptional(p);
    }

    private static RenderPipeline.Builder world(String name) {
        return RenderPipeline.builder().withLocation(id("pipeline/" + name))
                .withVertexShader(id("core/stage"))
                .withBindGroupLayout(STAGE)
                .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                .withVertexBinding(0, FORMAT)
                .withPrimitiveTopology(PrimitiveTopology.QUADS);
    }

    private static RenderPipeline.Builder screen(String name, String fragment) {
        return RenderPipeline.builder().withLocation(id("pipeline/" + name))
                .withVertexShader("core/screenquad")
                .withFragmentShader(id(fragment))
                .withBindGroupLayout(STAGE)
                .withPrimitiveTopology(PrimitiveTopology.TRIANGLES);
    }

    private static RenderPipeline post(String name, String define, boolean add) {
        return screen(name, "core/stage_post").withShaderDefine(define)
                .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
                .withColorTargetState(new ColorTargetState(add ? Optional.of(BlendFunction.ADDITIVE) : Optional.empty(), HDR, 15))
                .build();
    }

    private static RenderPipeline composite(String quality, int taps, int rays) {
        RenderPipeline.Builder b = screen("stage_composite_" + quality, "core/stage_post").withShaderDefine("COMPOSITE")
                .withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER1_SAMPLER2)
                .withColorTargetState(ColorTargetState.DEFAULT);
        if (taps > 0) {
            b.withShaderDefine("TAPS", taps).withShaderDefine("RAYS", rays);
        }
        return b.build();
    }

    /** Loads the class, which registers everything above. */
    public static void touch() {
    }
}
