package kris.paintingtweaks;

import kris.paintingtweaks.client.PaintingLighting;
import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import net.minecraft.client.renderer.entity.PaintingRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

import java.util.Arrays;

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

    private static void checkMixin(Class<?> target, String name) {
        if (Arrays.stream(target.getDeclaredMethods()).noneMatch(m -> m.getName().contains(name))) {
            throw new AssertionError("Missing mixin method " + name);
        }
    }
}
