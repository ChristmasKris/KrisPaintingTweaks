package kris.paintingtweaks.client;

import net.fabricmc.loader.api.FabricLoader;

final class ArtBrand {
    private ArtBrand() {}

    static String name(String namespace) {
        if ("minecraft".equals(namespace)) return "Minecraft";
        if ("minecraftpaintingmanager".equals(namespace)) return "Minecraft Painting Manager";
        return FabricLoader.getInstance().getModContainer(namespace)
                .map(mod -> mod.getMetadata().getName()).orElse(namespace);
    }
}
