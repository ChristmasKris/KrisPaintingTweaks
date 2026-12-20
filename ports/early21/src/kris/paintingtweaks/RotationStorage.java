package kris.paintingtweaks;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

// All dimensions use the overworld's storage, shared by every player in the save.
final class RotationStorage {
    private static final String ID = PaintingTweaks.MOD_ID + "_painting_rotation";
    private static final SavedData.Factory<PaintingRotation> FACTORY = new SavedData.Factory<>(
            PaintingRotation::new, (tag, registry) -> load(tag), null);

    static PaintingRotation get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, ID);
    }

    private static PaintingRotation load(CompoundTag tag) {
        return PaintingRotation.CODEC.parse(NbtOps.INSTANCE, tag).result().orElseGet(PaintingRotation::new);
    }
}
