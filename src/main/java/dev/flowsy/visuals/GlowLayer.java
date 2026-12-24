package dev.flowsy.visuals;

import net.minecraft.client.gl.Defines;
import net.minecraft.client.gl.ShaderProgramKey;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderPhase;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import net.minecraft.util.TriState;

/** Warstwa dodająca światło w kształcie przedmiotu, niezależnie od kolorów tekstury. */
final class GlowLayer extends RenderPhase {
    private static final ShaderProgramKey KEY = new ShaderProgramKey(
            Identifier.of("flowsyvisuals", "core/glow"), VertexFormats.POSITION_TEXTURE_COLOR, Defines.EMPTY);

    static final RenderLayer ITEM = RenderLayer.of("flowsy_glow", VertexFormats.POSITION_TEXTURE_COLOR,
            VertexFormat.DrawMode.QUADS, 1536, false, true, RenderLayer.MultiPhaseParameters.builder()
                    .program(new RenderPhase.ShaderProgram(KEY))
                    .texture(new RenderPhase.Texture(Identifier.ofVanilla("textures/atlas/blocks.png"), TriState.FALSE, false))
                    .transparency(LIGHTNING_TRANSPARENCY)
                    .cull(DISABLE_CULLING)
                    .writeMaskState(COLOR_MASK)
                    .build(false));

    /** Zapisuje tylko głębię, żeby poświata została wyłącznie dookoła przedmiotu. */
    static final RenderLayer MASK = RenderLayer.of("flowsy_mask", VertexFormats.POSITION_TEXTURE_COLOR,
            VertexFormat.DrawMode.QUADS, 1536, false, false, RenderLayer.MultiPhaseParameters.builder()
                    .program(new RenderPhase.ShaderProgram(KEY))
                    .texture(new RenderPhase.Texture(Identifier.ofVanilla("textures/atlas/blocks.png"), TriState.FALSE, false))
                    .cull(DISABLE_CULLING)
                    .writeMaskState(DEPTH_MASK)
                    .build(false));

    private GlowLayer() {
        super("flowsy_glow_dummy", () -> {
        }, () -> {
        });
    }
}
