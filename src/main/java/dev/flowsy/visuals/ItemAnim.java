package dev.flowsy.visuals;

import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

/** Transformacje przedmiotu w pierwszej osobie. */
public final class ItemAnim {
    public static final String[] SWING_NAMES = {"Cięcie", "Obrót", "Pchnięcie", "Płynny"};

    private static float kickPower;
    private static long kickAt;
    private static final float[] USE_BLEND = new float[2];
    private static final long[] LAST_FRAME = new long[2];

    static void kick(float power) {
        kickPower = power;
        kickAt = System.currentTimeMillis();
    }

    public static void apply(MatrixStack m, ItemStack item, float swing, int side, int hand, boolean using) {
        Config c = Config.get();
        if (!c.enabled || item.isEmpty() || item.isOf(Items.FILLED_MAP) || item.isOf(Items.CROSSBOW)) return;

        long now = System.currentTimeMillis();
        boolean sword = item.isIn(ItemTags.SWORDS);
        // środek przedmiotu, wokół którego skalujemy i obracamy
        float px = side * 0.56f, py = -0.52f, pz = -0.72f;
        m.translate(px, py, pz);

        if (c.itemTransform && (sword || !c.swordsOnly)) {
            m.translate(side * c.itemX, c.itemY, c.itemZ);
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * c.itemTilt));
            m.scale(c.itemScale, c.itemScale, c.itemScale);
        }

        if (c.swingAnim && sword && swing > 0f && !using) {
            float s = MathHelper.sin(swing * MathHelper.PI) * c.swingStrength;
            switch (c.swingStyle) {
                case 1 -> m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * -360f * smooth(swing)));
                case 2 -> m.translate(0, 0.08f * s, -0.35f * s);
                case 3 -> {
                    m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-25f * s));
                    m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * 15f * s));
                }
                default -> {
                    m.translate(-side * 0.12f * s, 0.05f * s, 0);
                    m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * 40f * s));
                }
            }
        }

        float kick = (now - kickAt) / 220f;
        if (c.itemKick && hand == 0 && kick < 1f) {
            float s = MathHelper.sin(kick * MathHelper.PI) * kickPower * c.hitIntensity;
            m.translate(0, 0.02f * s, 0.09f * s);
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-7f * s));
        }

        if (c.holdSway && swing == 0f && !using) {
            float t = (now % 3000L) / 3000f * MathHelper.TAU;
            m.translate(0, MathHelper.sin(t) * 0.012f, 0);
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(MathHelper.sin(t) * 1.5f));
        }

        // płynne wejście i wyjście z animacji używania przedmiotu
        float dt = Math.min(100, now - LAST_FRAME[hand]) / 1000f;
        LAST_FRAME[hand] = now;
        USE_BLEND[hand] += ((using ? 1f : 0f) - USE_BLEND[hand]) * (1f - (float) Math.exp(-14f * dt));
        if (c.smoothUse && USE_BLEND[hand] > 0.001f) {
            float u = USE_BLEND[hand];
            m.translate(-side * 0.05f * u, 0.04f * u, 0);
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * -6f * u));
        }

        m.translate(-px, -py, -pz);
    }

    private static float smooth(float t) {
        return t * t * (3f - 2f * t);
    }
}
