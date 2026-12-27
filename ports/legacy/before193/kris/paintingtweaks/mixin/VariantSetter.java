package kris.paintingtweaks.mixin;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.decoration.Painting;
import net.minecraft.world.entity.decoration.PaintingVariant;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

// Up to 1.19.2 the variant setter is private. Use it so the hitbox updates too.
@Mixin(Painting.class)
public interface VariantSetter {
    @Invoker("setVariant")
    void krispaintingtweaks$setVariant(Holder<PaintingVariant> variant);
}
