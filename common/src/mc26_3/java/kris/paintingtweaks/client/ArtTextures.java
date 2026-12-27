package kris.paintingtweaks.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

final class ArtTextures {
    private ArtTextures() {}

    static void upload(Identifier id, int width, int height, int[] argb) {
        var image = new NativeImage(width, height, false);
        DynamicTexture texture = null;
        try {
            for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) {
                int pixel = argb[y * width + x];
                image.setPixel(x, y, pixel);
            }
            texture = new DynamicTexture(id::toString, image);
            Minecraft.getInstance().getTextureManager().register(id, texture);
        } catch (RuntimeException ex) {
            if (texture != null) texture.close();
            else image.close();
            throw ex;
        }
    }
}
