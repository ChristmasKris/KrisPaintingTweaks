package kris.paintingtweaks;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.PaintingRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.entity.EntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@EventBusSubscriber(modid = PaintingTweaks.MOD_ID, value = Dist.CLIENT)
public final class PaintingClientTest {
    private static boolean pending = true;

    @SubscribeEvent
    public static void check(ClientTickEvent.Post event) throws ReflectiveOperationException {
        var client = Minecraft.getInstance();
        if (!pending || client.screen == null || client.getOverlay() != null) return;
        pending = false;
        try {
            var container = ModList.get().getModContainerById(PaintingTweaks.MOD_ID).orElseThrow();
            var factory = container.getCustomExtension(IConfigScreenFactory.class).orElseThrow();
            if (factory.createScreen(container, client.screen) == null) throw new AssertionError("Missing settings");
            var renderers = EntityRenderDispatcher.class.getDeclaredField("renderers");
            renderers.setAccessible(true);
            var renderer = ((Map<?, ?>) renderers.get(client.getEntityRenderDispatcher())).get(EntityType.PAINTING);
            var render = PaintingRenderer.class.getDeclaredMethod("renderPainting", PoseStack.class, VertexConsumer.class,
                    int[].class, int.class, int.class, TextureAtlasSprite.class, TextureAtlasSprite.class);
            render.setAccessible(true);
            var sprite = client.getPaintingTextures().getBackSprite();
            var lights = new ArrayList<Integer>();
            var buffer = (VertexConsumer) Proxy.newProxyInstance(VertexConsumer.class.getClassLoader(),
                    new Class<?>[]{VertexConsumer.class}, (proxy, method, args) -> {
                        if (method.getName().equals("setLight")) lights.add((int) args[0]);
                        return proxy;
                    });
            int left = LightTexture.pack(2, 12), right = LightTexture.pack(14, 4), middle = LightTexture.pack(8, 8);
            client.options.ambientOcclusion().set(true);
            for (boolean enabled : new boolean[]{true, false}) {
                PaintingTweaksConfig.get().smoothLighting = enabled;
                lights.clear();
                render.invoke(renderer, new PoseStack(), buffer, new int[]{left, right}, 2, 1, sprite, sprite);
                int seamL = enabled ? middle : left, seamR = enabled ? middle : right;
                var expected = new ArrayList<>(List.of(seamL, left, left, seamL));
                expected.addAll(Collections.nCopies(20, left));
                expected.addAll(List.of(right, seamR, seamR, right));
                expected.addAll(Collections.nCopies(20, right));
                if (!expected.equals(lights)) throw new AssertionError("Unexpected painting lighting " + lights);
            }
            org.slf4j.LoggerFactory.getLogger("krispaintingtweaks-test").info("NeoForge 1.21.4 painting vertices and Cloth Config passed");
        } finally {
            client.stop();
        }
    }
}
