package kris.paintingtweaks;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.level.saveddata.SavedData;

abstract class WorldRotation extends SavedData {
    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registry) {
        return (CompoundTag) PaintingRotation.CODEC.encodeStart(NbtOps.INSTANCE, (PaintingRotation) this)
                .result().orElseThrow();
    }
}
