package kris.paintingtweaks;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.SavedDataStorage;

import java.util.List;
import java.util.UUID;

public final class ImportTest implements DedicatedServerModInitializer {
    @Override
    public void onInitializeServer() {
        if (!Boolean.getBoolean("krispaintingtweaks.testImport")) return;
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            // A local world can pass packets directly. Exercise the actual wire codecs too.
            var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), server.registryAccess());
            try {
                var query = new ActionPacket(ActionPacket.QUERY);
                var fromClient = ServerboundCustomPayloadPacket.STREAM_CODEC;
                fromClient.encode(buffer, new ServerboundCustomPayloadPacket(query));
                if (!query.equals(fromClient.decode(buffer).payload()) || buffer.isReadable()) {
                    throw new AssertionError("Could not decode the client's action query");
                }
                var permissions = new ActionPacket((byte) (ActionPacket.CYCLE | ActionPacket.REPEAT));
                var fromServer = ClientboundCustomPayloadPacket.GAMEPLAY_STREAM_CODEC;
                fromServer.encode(buffer, new ClientboundCustomPayloadPacket(permissions));
                if (!permissions.equals(fromServer.decode(buffer).payload()) || buffer.isReadable()) {
                    throw new AssertionError("Could not decode the server's permissions");
                }
                System.out.println("Painting action packet round trips passed");
            } finally {
                buffer.release();
            }
            UUID id = UUID.randomUUID();
            var data = JsonParser.parseString("""
                    {"%s":{"1x1":["minecraft:kebab","minecraft:aztec"]}}
                    """.formatted(id));
            var saved = PaintingRotation.CODEC.parse(JsonOps.INSTANCE, data).getOrThrow();
            var type = RotationStorage.Legacy.type;
            server.globalAttachments().setAttached(type, saved);
            if (RotationStorage.get(server) != saved) throw new AssertionError("Legacy attachment was ignored");
            server.globalAttachments().removeAttached(type);
            var ids = PaintingRotation.history(server, id).get("1x1");
            if (!List.of("minecraft:kebab", "minecraft:aztec").equals(ids)) {
                throw new AssertionError("Painting history did not survive the transfer to world data");
            }
            System.out.println("Painting history import passed");

            // Reopen via a new storage instance so an in-memory value cannot hide read errors.
            server.getDataStorage().saveAndJoin();
            try (var fresh = new SavedDataStorage(server.getWorldPath(LevelResource.DATA),
                    server.getFixerUpper(), server.registryAccess())) {
                var disk = fresh.get(RotationStorage.ROTATION);
                if (disk == null || !data.equals(PaintingRotation.CODEC.encodeStart(JsonOps.INSTANCE, disk).getOrThrow())) {
                    throw new AssertionError("Imported painting history did not survive a disk reload");
                }
                System.out.println("Painting history disk reload passed");
            }
        });
    }
}
