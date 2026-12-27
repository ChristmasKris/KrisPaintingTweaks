package kris.paintingtweaks.client;

import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.minecraft.client.Minecraft;

public final class PaintingLighting {
    private static final int LIGHT_CHANNELS = 0x00FF00FF;

    private PaintingLighting() {
    }

    public static int frontLight(float x, float y, int width, int height, int[] tileLights, int originalLight) {
        if (tileLights.length == 1 || !Minecraft.getInstance().options.ambientOcclusion().get()) {
            return originalLight;
        }

        if (!PaintingTweaksConfig.get().smoothLighting) {
            return originalLight;
        }

        // Each shared corner samples the same adjacent tiles. At the perimeter, repeat the edge tile.
        int cornerX = (int) (x + width * 0.5f);
        int cornerY = (int) (y + height * 0.5f);
        // On a one-tile strip both rows or both columns are identical.
        // Average the two distinct samples once, including along the ends.
        if (width == 1 || height == 1) {
            int index = width == 1 ? cornerY : cornerX;
            int last = Math.max(width, height) - 1;
            int a = tileLights[Math.max(index - 1, 0)] & LIGHT_CHANNELS;
            int b = tileLights[Math.min(index, last)] & LIGHT_CHANNELS;
            return ((a + b) >>> 1) & LIGHT_CHANNELS;
        }
        int left = Math.max(0, cornerX - 1);
        int right = Math.min(width - 1, cornerX);
        int lowerRow = Math.max(0, cornerY - 1) * width;
        int upperRow = Math.min(height - 1, cornerY) * width;

        // Block and sky light occupy separate 16-bit lanes. Four 8-bit samples
        // fit in each lane, so one integer average gives the same two values
        // as smoothWeightedBlend with four equal weights, including black tiles.
        int sum = (tileLights[lowerRow + left] & LIGHT_CHANNELS)
                + (tileLights[lowerRow + right] & LIGHT_CHANNELS)
                + (tileLights[upperRow + left] & LIGHT_CHANNELS)
                + (tileLights[upperRow + right] & LIGHT_CHANNELS);
        return (sum >>> 2) & LIGHT_CHANNELS;
    }
}
