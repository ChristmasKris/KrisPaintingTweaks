package kris.paintingtweaks;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedDataType;

final class RotationStorage {
    private static final Identifier ID = Identifier.fromNamespaceAndPath(PaintingTweaks.MOD_ID, "painting_rotation");
    // Vanilla calls the data fixer on every disk read, even at the current data version.
    // Use the same level data type as the earlier ports for the UUID-keyed history.
    static final SavedDataType<PaintingRotation> ROTATION = new SavedDataType<>(
            ID, PaintingRotation::new, PaintingRotation.CODEC, DataFixTypes.LEVEL);
    private static boolean canImport;

    static void register() {
        canImport = FabricLoader.getInstance().isModLoaded("fabric-data-attachment-api-v1");
        if (canImport) Legacy.register();
    }

    static PaintingRotation get(MinecraftServer server) {
        var storage = server.getDataStorage();
        var current = storage.get(ROTATION);
        if (current != null) return current;
        var previous = canImport ? Legacy.read(server) : null;
        var rotation = previous == null ? new PaintingRotation() : previous;
        storage.set(ROTATION, rotation);
        if (previous != null) rotation.setDirty();
        return rotation;
    }

    // Only resolve Fabric API on installations that can read the 26.3 attachment.
    static final class Legacy {
        static AttachmentType<PaintingRotation> type;

        static void register() {
            type = AttachmentRegistry.createPersistent(ID, PaintingRotation.CODEC);
        }

        static PaintingRotation read(MinecraftServer server) {
            return server.globalAttachments().getAttached(type);
        }
    }
}
