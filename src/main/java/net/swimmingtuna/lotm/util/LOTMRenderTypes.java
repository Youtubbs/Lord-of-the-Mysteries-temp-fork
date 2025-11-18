package net.swimmingtuna.lotm.util;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.Util;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.TheEndPortalRenderer;
import net.minecraft.resources.ResourceLocation;
import net.swimmingtuna.lotm.entity.Renderers.BlackHoleEntityRenderer;
import org.jetbrains.annotations.NotNull;

import java.util.OptionalDouble;
import java.util.function.Function;

public class LOTMRenderTypes extends RenderType {
    private static final Function<ResourceLocation, RenderType> GLOW = Util.memoize(resourceLocation ->
            create("glow", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, false, CompositeState.builder()
                    .setShaderState(RENDERTYPE_ENERGY_SWIRL_SHADER)
                    .setTextureState(new TextureStateShard(resourceLocation, false, false))
                    .setTransparencyState(ADDITIVE_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setLightmapState(LIGHTMAP)
                    .setOverlayState(OVERLAY)
                    .createCompositeState(false)));
    private static final Function<ResourceLocation, RenderType> ENERGY = Util.memoize(resourceLocation ->
            create("energy", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, true, true, CompositeState.builder()
                    .setShaderState(RENDERTYPE_BEACON_BEAM_SHADER)
                    .setTextureState(new TextureStateShard(resourceLocation, false, false))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setOverlayState(OVERLAY)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false)));
    private static final Function<ResourceLocation, RenderType> EYES = Util.memoize(resourceLocation ->
            create("six_eyes", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, true, CompositeState.builder()
                    .setShaderState(RENDERTYPE_EYES_SHADER)
                    .setTextureState(new TextureStateShard(resourceLocation, false, false))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false)));
    private static final RenderType LIGHTNING = create("lightning", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 256,
            false, true, CompositeState.builder()
                    .setShaderState(RENDERTYPE_LIGHTNING_SHADER)
                    .setTransparencyState(LIGHTNING_TRANSPARENCY)
                    .createCompositeState(false));

    public static final RenderType END_PORTAL_NO_CULL = RenderType.create(
            "end_portal_no_cull",
            DefaultVertexFormat.POSITION,
            VertexFormat.Mode.QUADS,
            256,
            false,
            false,
            RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.RENDERTYPE_END_PORTAL_SHADER)
                    .setTextureState(RenderStateShard.MultiTextureStateShard.builder()
                            .add(TheEndPortalRenderer.END_SKY_LOCATION, false, false)
                            .add(TheEndPortalRenderer.END_PORTAL_LOCATION, false, false)
                            .build())
                    .setCullState(RenderStateShard.NO_CULL)
                    .createCompositeState(false)
    );

    public static final RenderType BLACK_HOLE_RING = RenderType.create(
            "end_portal_no_cull",
            DefaultVertexFormat.POSITION,
            VertexFormat.Mode.QUADS,
            256,
            false,
            false,
            RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.RENDERTYPE_END_PORTAL_SHADER)
                    .setTextureState(RenderStateShard.MultiTextureStateShard.builder()
                            .add(TheEndPortalRenderer.END_SKY_LOCATION, false, false)
                            .add(BlackHoleEntityRenderer.BLACK_HOLE_RING, false, false)
                            .build())
                    .setCullState(RenderStateShard.NO_CULL)
                    .createCompositeState(false)
    );



    public static final RenderType NO_CULL_SOLID = RenderType.create(
            "black_hole_no_cull",
            DefaultVertexFormat.BLOCK,
            VertexFormat.Mode.QUADS,
            256,
            false,
            true,
            RenderType.CompositeState.builder()
                    .setShaderState(RenderType.ShaderStateShard.RENDERTYPE_SOLID_SHADER)
                    .setTextureState(RenderType.TextureStateShard.NO_TEXTURE)
                    .setTransparencyState(RenderType.TransparencyStateShard.NO_TRANSPARENCY)
                    .setCullState(RenderType.CullStateShard.NO_CULL)
                    .setLightmapState(RenderType.LightmapStateShard.LIGHTMAP)
                    .setOverlayState(RenderType.OverlayStateShard.OVERLAY)
                    .createCompositeState(false)
    );

        public static final RenderType DIVINATION_LINES_NO_DEPTH = RenderType.create(
                        "divination_lines_no_depth",
                        DefaultVertexFormat.POSITION_COLOR,
                        VertexFormat.Mode.LINES,
                        256,
                        false,
                        false,
                        RenderType.CompositeState.builder()
                                        .setShaderState(RenderType.ShaderStateShard.RENDERTYPE_LINES_SHADER)
                                        .setLineState(new RenderType.LineStateShard(OptionalDouble.of(2.0D)))
                                        .setLayeringState(RenderType.LayeringStateShard.VIEW_OFFSET_Z_LAYERING)
                                        .setTransparencyState(RenderType.TransparencyStateShard.TRANSLUCENT_TRANSPARENCY)
                                        .setDepthTestState(RenderType.DepthTestStateShard.NO_DEPTH_TEST)
                                        .setCullState(RenderType.CullStateShard.NO_CULL)
                                        .setWriteMaskState(RenderType.WriteMaskStateShard.COLOR_WRITE)
                                        .createCompositeState(false)
        );

    public static final RenderType DIVINATION_RIBBON = RenderType.create(
            "divination_ribbon",
            DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS,
            256,
            false,
            false,
            RenderType.CompositeState.builder()
                    .setShaderState(RenderType.ShaderStateShard.POSITION_COLOR_SHADER)
                    .setTextureState(RenderType.TextureStateShard.NO_TEXTURE)
                    .setLayeringState(RenderType.LayeringStateShard.VIEW_OFFSET_Z_LAYERING)
                    .setTransparencyState(RenderType.TransparencyStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setDepthTestState(RenderType.DepthTestStateShard.LEQUAL_DEPTH_TEST)
                    .setCullState(RenderType.CullStateShard.NO_CULL)
                    .setLightmapState(RenderType.LightmapStateShard.NO_LIGHTMAP)
                    .setWriteMaskState(RenderType.WriteMaskStateShard.COLOR_WRITE)
                    .createCompositeState(false)
    );

    public static final RenderType DIVINATION_RIBBON_NO_DEPTH = RenderType.create(
            "divination_ribbon_no_depth",
            DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS,
            256,
            false,
            false,
            RenderType.CompositeState.builder()
                    .setShaderState(RenderType.ShaderStateShard.POSITION_COLOR_SHADER)
                    .setTextureState(RenderType.TextureStateShard.NO_TEXTURE)
                    .setLayeringState(RenderType.LayeringStateShard.VIEW_OFFSET_Z_LAYERING)
                    .setTransparencyState(RenderType.TransparencyStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setDepthTestState(RenderType.DepthTestStateShard.NO_DEPTH_TEST)
                    .setCullState(RenderType.CullStateShard.NO_CULL)
                    .setLightmapState(RenderType.LightmapStateShard.NO_LIGHTMAP)
                    .setWriteMaskState(RenderType.WriteMaskStateShard.COLOR_WRITE)
                    .createCompositeState(false)
    );

    public static final RenderType DIVINATION_BUBBLE = RenderType.create(
            "divination_bubble",
            DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS,
            512,
            false,
            false,
            RenderType.CompositeState.builder()
                    .setShaderState(RenderType.ShaderStateShard.POSITION_COLOR_SHADER)
                    .setTextureState(RenderType.TextureStateShard.NO_TEXTURE)
                    .setLayeringState(RenderType.LayeringStateShard.VIEW_OFFSET_Z_LAYERING)
                    .setTransparencyState(RenderType.TransparencyStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setDepthTestState(RenderType.DepthTestStateShard.LEQUAL_DEPTH_TEST)
                    .setCullState(RenderType.CullStateShard.NO_CULL)
                    .setLightmapState(RenderType.LightmapStateShard.NO_LIGHTMAP)
                    .setWriteMaskState(RenderType.WriteMaskStateShard.COLOR_WRITE)
                    .createCompositeState(false)
    );

    public LOTMRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode, int bufferSize, boolean affectsCrumbling, boolean sortOnUpload, Runnable setupState, Runnable clearState) {
        super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setupState, clearState);
    }

    public static RenderType glow(ResourceLocation resourceLocation) {
        return GLOW.apply(resourceLocation);
    }

    public static RenderType energy(ResourceLocation resourceLocation) {
        return ENERGY.apply(resourceLocation);
    }

    public static @NotNull RenderType eyes(@NotNull ResourceLocation resourceLocation) {
        return EYES.apply(resourceLocation);
    }

    public static @NotNull RenderType lightning() {
        return LIGHTNING;

    }
}
