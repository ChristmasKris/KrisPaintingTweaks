package kris.paintingtweaks;

import net.minecraft.world.entity.decoration.painting.Painting;

public final class PaintingDrops {
    public static final ThreadLocal<Painting> PRESERVED = new ThreadLocal<>();

    private PaintingDrops() {}

    // Mirror the scoped value used on Java 25, including nested drops and exceptions.
    public static void preserve(Painting painting, Runnable action) {
        var previous = PRESERVED.get();
        PRESERVED.set(painting);
        try {
            action.run();
        } finally {
            if (previous == null) PRESERVED.remove();
            else PRESERVED.set(previous);
        }
    }
}
