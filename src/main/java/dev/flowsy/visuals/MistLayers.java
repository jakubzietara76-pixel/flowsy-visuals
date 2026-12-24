package dev.flowsy.visuals;

import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderPhase;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import net.minecraft.util.TriState;

/** Warstwy dla kłębów mgły i świecących cząsteczek (nie zapisują głębi). */
final class MistLayers extends RenderPhase {
    static final RenderLayer PUFF = layer("flowsy_puff", "puff.png", TRANSLUCENT_TRANSPARENCY);
    static final RenderLayer MOTES = layer("flowsy_motes", "motes.png", LIGHTNING_TRANSPARENCY);

    private static RenderLayer layer(String name, String texture, RenderPhase.Transparency transparency) {
        return RenderLayer.of(name, VertexFormats.POSITION_TEXTURE_COLOR, VertexFormat.DrawMode.QUADS, 1536,
                false, true, RenderLayer.MultiPhaseParameters.builder()
                        .program(new RenderPhase.ShaderProgram(ShaderProgramKeys.POSITION_TEX_COLOR))
                        .texture(new RenderPhase.Texture(Identifier.of("flowsyvisuals", texture), TriState.TRUE, false))
                        .transparency(transparency)
                        .cull(DISABLE_CULLING)
                        .writeMaskState(COLOR_MASK)
                        .build(false));
    }

    private MistLayers() {
        super("flowsy_mist_dummy", () -> {
        }, () -> {
        });
    }
}
