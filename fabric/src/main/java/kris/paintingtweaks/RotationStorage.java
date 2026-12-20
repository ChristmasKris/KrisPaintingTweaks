package kris.paintingtweaks;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;

final class RotationStorage {
    private static AttachmentType<PaintingRotation> rotation;

    static void register() {
        rotation = AttachmentRegistry.createPersistent(
                Identifier.fromNamespaceAndPath(PaintingTweaks.MOD_ID, "painting_rotation"), PaintingRotation.CODEC);
    }

    static PaintingRotation get(MinecraftServer server) {
        return server.globalAttachments().getAttachedOrCreate(rotation, PaintingRotation::new);
    }
}
