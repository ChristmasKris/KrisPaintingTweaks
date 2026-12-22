package kris.paintingtweaks;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import kris.paintingtweaks.client.FramedMapBuffers;
import kris.paintingtweaks.client.MapLighting;
import kris.paintingtweaks.client.PaintingLighting;
import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import net.minecraft.client.renderer.entity.ItemFrameRenderer;
import net.minecraft.client.renderer.entity.PaintingRenderer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Mod.EventBusSubscriber(modid = PaintingTweaks.MOD_ID, value = Dist.CLIENT)
public final class PaintingClientTest {
    private static boolean pending = Boolean.getBoolean("krispaintingtweaks.clientTest");

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (!pending || event.phase != TickEvent.Phase.END) return;
        Minecraft client = Minecraft.getInstance();
        if (client.getOverlay() != null || client.screen == null) return;
        pending = false;
        try {
            checkMixin(ItemFrameRenderer.class, "mapBuffers");
            checkMapRenderer(client);
            checkMixin(PaintingRenderer.class, "frontLight");
            checkMixin(DebugScreenOverlay.class, "addPaintingId");
            client.options.ambientOcclusion().set(true);
            int[] tiles = {0xC00020, 0x4000E0};
            if (PaintingLighting.frontLight(0, 0.5f, 2, 1, tiles, tiles[0]) != 0x800080) {
                throw new AssertionError("Painting light seam did not blend");
            }
            PaintingTweaksConfig.get().smoothLighting = false;
            if (PaintingLighting.frontLight(0, 0.5f, 2, 1, tiles, tiles[0]) != tiles[0]) {
                throw new AssertionError("Disabled lighting changed vanilla light");
            }
            var mods = ModList.get();
            var factory = mods.getModContainerById(PaintingTweaks.MOD_ID).orElseThrow()
                    .getCustomExtension(ConfigScreenFactory.class);
            if (factory.isPresent() != mods.isLoaded("cloth_config")) {
                throw new AssertionError("Cloth availability mismatch");
            }
            if (factory.isPresent() && factory.get().screenFunction().apply(client, client.screen) == null) {
                throw new AssertionError("Settings unavailable");
            }
            System.out.println("NeoForge painting client tests passed with Cloth Config " + factory.isPresent());
        } finally {
            client.stop();
        }
    }

    private static void checkMapRenderer(Minecraft client) {
        var lights = new ArrayList<Integer>();
        var vertex = (VertexConsumer) Proxy.newProxyInstance(VertexConsumer.class.getClassLoader(),
                new Class<?>[]{VertexConsumer.class}, (proxy, method, args) -> {
                    if (method.getName().equals("uv2") && args.length == 1) lights.add((int) args[0]);
                    return proxy;
                });
        var renderer = client.gameRenderer.getMapRenderer();
        var map = MapItemSavedData.createForClient((byte) 0, false, Level.OVERWORLD);
        var source = new FramedMapBuffers(type -> vertex, new MapLighting(16, 32, 48, 64));
        // Reuse one map instance first on a wall, then held, then in an isolated frame.
        renderer.render(new PoseStack(), source, 0, map, true, 80);
        renderer.render(new PoseStack(), source, 0, map, false, 96);
        renderer.render(new PoseStack(), source.delegate(), 0, map, true, 112);
        if (!lights.equals(List.of(16, 32, 48, 64, 96, 96, 96, 96, 112, 112, 112, 112))) {
            throw new AssertionError("Unexpected framed and held map light " + lights);
        }
    }

    private static void checkMixin(Class<?> target, String name) {
        if (Arrays.stream(target.getDeclaredMethods()).noneMatch(m -> m.getName().contains(name))) {
            throw new AssertionError("Missing mixin method " + name);
        }
    }
}
