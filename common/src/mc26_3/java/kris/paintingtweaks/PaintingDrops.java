package kris.paintingtweaks;

import net.minecraft.world.entity.decoration.painting.Painting;

/** Carries a direct survival break through vanilla's drop checks without retaining an entity. */
public final class PaintingDrops {
    public static final ScopedValue<Painting> PRESERVED = ScopedValue.newInstance();

    private PaintingDrops() {
    }
}
