package kris.paintingtweaks;

import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedDataType;

final class RotationStorage {
    private static final SavedDataType<PaintingRotation> ROTATION = new SavedDataType<>(
            PaintingTweaks.MOD_ID + "_painting_rotation", PaintingRotation::new,
            PaintingRotation.CODEC, DataFixTypes.LEVEL);

    static PaintingRotation get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(ROTATION);
    }
}
