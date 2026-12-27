package kris.paintingtweaks.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureProvider2d;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

final class ArtTextures {
    private ArtTextures() {}

    // Texture providers own their source on 26.4. ArtCache releases these on reload.
    static void upload(Identifier id, int width, int height, int[] argb) {
        Minecraft.getInstance().getTextureManager().registerProvider(id, new TextureProvider2d() {
            @Override
            public TextureContents prepareState(ResourceManager manager, Identifier name) {
                var image = new NativeImage(width, height, false);
                for (int y = 0; y < height; y++) {
                    for (int x = 0; x < width; x++) image.setPixel(x, y, argb[y * width + x]);
                }
                return new TextureContents(image, null);
            }
        });
    }
}
