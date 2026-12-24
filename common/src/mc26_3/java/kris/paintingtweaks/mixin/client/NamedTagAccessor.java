package kris.paintingtweaks.mixin.client;

import net.minecraft.core.HolderSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

// Both loaders replace this immutable list on every tag rebind, even when
// the named tag and its size stay the same.
@Mixin(HolderSet.Named.class)
public interface NamedTagAccessor {
    @Accessor("contents")
    List<?> krispaintingtweaks$contents();
}
