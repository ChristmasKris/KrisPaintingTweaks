package kris.paintingtweaks.client;

import kris.paintingtweaks.ActionNetwork;
import kris.paintingtweaks.ActionPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.Connection;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ExtensionPoint;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

public final class ActionClient {
    private ActionClient() {}

    public static void register() {
        FMLJavaModLoadingContext.get().getModEventBus().addListener(ActionClient::onSetup);
        MinecraftForge.EVENT_BUS.addListener(PreviewLabel::render);
        if (ModList.get().isLoaded("cloth-config")) {
            ModLoadingContext.get().registerExtensionPoint(ExtensionPoint.CONFIGGUIFACTORY,
                    () -> (client, parent) -> SettingsScreen.create(parent));
        }
    }

    private static void onSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> TweakKeys.register("key.categories.krispaintingtweaks",
                ClientRegistry::registerKeyBinding));
    }

    public static void permissions(Connection source, byte flags) {
        Minecraft client = Minecraft.getInstance();
        ClientPacketListener listener = client.getConnection();
        if (listener != null && listener.getConnection() == source && client.player != null) {
            TweakKeys.permissions(client.player, flags);
        }
    }

    static boolean available() {
        ClientPacketListener listener = Minecraft.getInstance().getConnection();
        if (listener == null) return false;
        Connection connection = listener.getConnection();
        return connection.isMemoryConnection() || ActionNetwork.CHANNEL.isRemotePresent(connection);
    }

    static void send(ActionPacket packet) {
        ActionNetwork.CHANNEL.sendToServer(packet);
    }
}
