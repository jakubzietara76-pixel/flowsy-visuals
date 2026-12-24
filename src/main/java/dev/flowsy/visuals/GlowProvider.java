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

    private final boolean outlineOnly;

    public GlowProvider(VertexConsumerProvider target, boolean outlineOnly) {
        this.target = target;
        this.outlineOnly = outlineOnly;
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
            if (outlineOnly) {
                if (atlas) atlasVertices.addAll(recorder.vertices);
                return; // sam przedmiot nie jest rysowany
            }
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
        // wierzchołki są w układzie kamery: skalowanie o 1.05 odsuwa je bez zmiany obrazu na ekranie
        float back = outlineOnly ? 1.05f : 1f;
        if (outlineOnly) {
            VertexConsumer mask = target.getBuffer(GlowLayer.MASK);
            for (Vertex v : atlasVertices) v.write(mask, 0, 0, 0, 255, 255, 255, 255);
        }
        VertexConsumer glow = target.getBuffer(GlowLayer.ITEM);
        // trzy obwódki: od jasnej przy krawędzi po delikatną dalej
        for (int ring = 1; ring <= 3; ring++) {
            float strength = ring == 1 ? (outlineOnly ? 0.55f : 0.11f) : ring == 2 ? (outlineOnly ? 0.22f : 0.05f)
                    : (outlineOnly ? 0.08f : 0f);
            int alpha = Math.round(255 * k * strength);
            if (alpha <= 0) continue;
            float d = 0.0055f * ring;
            for (int i = 0; i < 8; i++) {
                float dx = (float) Math.cos(i * Math.PI / 4) * d, dy = (float) Math.sin(i * Math.PI / 4) * d;
                for (Vertex v : atlasVertices) {
                    glow.vertex(v.x * back + dx, v.y * back + dy, v.z * back).texture(v.u, v.w).color(r, g, b, alpha);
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
