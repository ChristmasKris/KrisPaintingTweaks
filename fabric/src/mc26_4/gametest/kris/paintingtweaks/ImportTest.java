package kris.paintingtweaks;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

import java.util.List;
import java.util.UUID;

public final class ImportTest implements DedicatedServerModInitializer {
    @Override
    public void onInitializeServer() {
        if (!Boolean.getBoolean("krispaintingtweaks.testImport")) return;
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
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
        });
    }
}
