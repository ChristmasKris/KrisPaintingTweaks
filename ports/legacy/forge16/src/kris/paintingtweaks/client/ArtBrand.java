package kris.paintingtweaks.client;

import net.minecraftforge.fml.ModList;

final class ArtBrand {
    private ArtBrand() {}

    static String name(String namespace) {
        if ("minecraft".equals(namespace)) return "Minecraft";
        if ("minecraftpaintingmanager".equals(namespace)) return "Minecraft Painting Manager";
        return ModList.get().getModContainerById(namespace)
                .map(mod -> mod.getModInfo().getDisplayName()).orElse(namespace);
    }
}
