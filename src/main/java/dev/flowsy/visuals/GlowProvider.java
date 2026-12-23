package dev.flowsy.visuals;

import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.TexturedRenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Zbiera wierzchołki przedmiotu w ręce, a potem rysuje go półprzezroczysto
 * i dokłada kolorową poświatę (kilka lekko przesuniętych, dodawanych kopii).
 */
public final class GlowProvider implements VertexConsumerProvider {
    private final VertexConsumerProvider target;
    private final Map<RenderLayer, Recorder> layers = new LinkedHashMap<>();

    public GlowProvider(VertexConsumerProvider target) {
        this.target = target;
    }

    @Override
    public VertexConsumer getBuffer(RenderLayer layer) {
        return layers.computeIfAbsent(layer, l -> new Recorder());
    }

    public void flush() {
        Config c = Config.get();
        List<Vertex> atlasVertices = new ArrayList<>();
        layers.forEach((layer, recorder) -> {
            String name = layer.toString();
            boolean atlas = name.contains("atlas/blocks") && !name.contains("glint");
            // warstwa z przezroczystością, żeby alfa działała też dla bloków
            VertexConsumer out = target.getBuffer(atlas ? TexturedRenderLayers.getItemEntityTranslucentCull() : layer);
            for (Vertex v : recorder.vertices) {
                v.write(out, 0, 0, 0, v.r, v.g, v.b, atlas ? Math.round(v.a * c.itemAlpha) : v.a);
            }
            if (atlas) atlasVertices.addAll(recorder.vertices);
        });

        if (c.itemGlowStrength <= 0f || atlasVertices.isEmpty()) return;
        int rgb = Effects.rgb(Effects.cycled(c.itemHue, c.itemRainbow));
        float pulse = 0.85f + 0.15f * (float) Math.sin((System.currentTimeMillis() % 100_000L) / 300.0);
        float k = c.itemGlowStrength * pulse;
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
        VertexConsumer glow = target.getBuffer(GlowLayer.ITEM);
        // dwie obwódki: bliższa mocniejsza, dalsza słabsza
        for (int ring = 1; ring <= 2; ring++) {
            int alpha = Math.round(255 * k * (ring == 1 ? 0.11f : 0.05f));
            float d = 0.007f * ring;
            for (int x = -1; x <= 1; x++) {
                for (int y = -1; y <= 1; y++) {
                    for (int z = -1; z <= 1; z++) {
                        if (Math.abs(x) + Math.abs(y) + Math.abs(z) != 1 && Math.abs(x * y * z) != 1) continue;
                        for (Vertex v : atlasVertices) v.write(glow, x * d, y * d, z * d, r, g, b, alpha);
                    }
                }
            }
        }
    }

    private static final class Vertex {
        float x, y, z, u, w, nx, ny, nz;
        int r = 255, g = 255, b = 255, a = 255;
        int overlayU, overlayV, lightU, lightV;

        void write(VertexConsumer out, float dx, float dy, float dz, int red, int green, int blue, int alpha) {
            out.vertex(x + dx, y + dy, z + dz).color(red, green, blue, alpha).texture(u, w)
                    .overlay(overlayU, overlayV).light(lightU, lightV).normal(nx, ny, nz);
        }
    }

    private static final class Recorder implements VertexConsumer {
        final List<Vertex> vertices = new ArrayList<>();
        private Vertex current = new Vertex();

        @Override
        public VertexConsumer vertex(float x, float y, float z) {
            current = new Vertex();
            current.x = x;
            current.y = y;
            current.z = z;
            vertices.add(current);
            return this;
        }

        @Override
        public VertexConsumer color(int red, int green, int blue, int alpha) {
            current.r = red;
            current.g = green;
            current.b = blue;
            current.a = alpha;
            return this;
        }

        @Override
        public VertexConsumer texture(float u, float v) {
            current.u = u;
            current.w = v;
            return this;
        }

        @Override
        public VertexConsumer overlay(int u, int v) {
            current.overlayU = u;
            current.overlayV = v;
            return this;
        }

        @Override
        public VertexConsumer light(int u, int v) {
            current.lightU = u;
            current.lightV = v;
            return this;
        }

        @Override
        public VertexConsumer normal(float x, float y, float z) {
            current.nx = x;
            current.ny = y;
            current.nz = z;
            return this;
        }
    }
}
