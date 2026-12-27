package kris.paintingtweaks.mixin.client;

import java.util.Map;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(TextureManager.class)
public interface ArtTexturesAccessor {
    @Accessor("byPath")
    Map<ResourceLocation, AbstractTexture> krispaintingtweaks$textures();
}
