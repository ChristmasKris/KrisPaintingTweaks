package kris.paintingtweaks;

import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedDataType;

final class RotationStorage {
    private static final SavedDataType<PaintingRotation> ROTATION = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(PaintingTweaks.MOD_ID, "painting_rotation"),
            PaintingRotation::new, PaintingRotation.CODEC, null);

    static PaintingRotation get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(ROTATION);
    }
}
