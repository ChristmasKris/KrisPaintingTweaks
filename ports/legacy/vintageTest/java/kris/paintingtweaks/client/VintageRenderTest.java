package kris.paintingtweaks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import kris.paintingtweaks.MotiveAccess;
import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

import java.util.ArrayList;
import java.util.List;

// Capture the light coordinates emitted by the actual legacy renderers.
final class VintageRenderTest implements VertexConsumer {
    private final List<Integer> samples = new ArrayList<>();

    private static List<Integer> render(Minecraft client, Entity entity) {
        var output = new VintageRenderTest();
        client.getEntityRenderDispatcher().getRenderer(entity).render(
                entity, 0, 1, new PoseStack(), type -> output, 0);
        return output.samples;
    }

    static void verify(Minecraft client) {
        var config = PaintingTweaksConfig.get();
        var level = client.level;
        var anchor = client.player.blockPosition().above(5);
        var source = anchor.north();
        level.setBlockAndUpdate(source, Blocks.GLOWSTONE.defaultBlockState());
        var engine = level.getLightEngine();
        engine.checkBlock(source);
        engine.runUpdates(Integer.MAX_VALUE, true, true);

        var design = MotiveAccess.find(new ResourceLocation("minecraft:match")).orElseThrow();
        var painting = new MotiveAccess.Probe(level, anchor, Direction.NORTH, design);
        config.smoothLighting = false;
        var vanilla = render(client, painting);
        config.smoothLighting = true;
        var smooth = render(client, painting);
        if (smooth.size() != 4 * 24 || vanilla.size() != smooth.size() || smooth.equals(vanilla)) {
            throw new AssertionError("Expected light changes on the 2x2 painting: " + vanilla);
        }
        for (int i = 0; i < smooth.size(); i++) {
            if (i % 24 >= 4 && !smooth.get(i).equals(vanilla.get(i))) {
                throw new AssertionError("Changed painting back or side");
            }
        }

        level.setMapData(new MapItemSavedData("map_42"));
        var frame = map(client, anchor, -301);
        MapLighting.beginFrame();
        var isolated = render(client, frame);
        map(client, anchor.west(), -302);
        MapLighting.beginFrame();
        config.smoothMapLighting = false;
        var flat = render(client, frame);
        config.smoothMapLighting = true;
        var pair = render(client, frame);
        frame.setRotation(1);
        var rotated = render(client, frame);
        if (flat.size() != 4 || !flat.equals(isolated) || flat.equals(pair)
                || pair.equals(rotated) || !pair.stream().sorted().toList().equals(rotated.stream().sorted().toList())) {
            throw new AssertionError("Unexpected map lighting: " + isolated + " " + flat + " " + pair + " " + rotated);
        }
        level.removeEntity(-301);
        level.removeEntity(-302);
        MapLighting.beginFrame();
        level.setBlockAndUpdate(source, Blocks.AIR.defaultBlockState());
    }

    private static ItemFrame map(Minecraft client, BlockPos position, int id) {
        var frame = new ItemFrame(client.level, position, Direction.NORTH);
        var stack = new ItemStack(Items.FILLED_MAP);
        stack.getOrCreateTag().putInt("map", 42);
        frame.setItem(stack);
        frame.setInvisible(true);
        client.level.putNonPlayerEntity(id, frame);
        return frame;
    }

    @Override public VertexConsumer uv2(int block, int sky) {
        samples.add(block | sky << 16);
        return this;
    }
    @Override public VertexConsumer vertex(double x, double y, double z) { return this; }
    @Override public VertexConsumer color(int r, int g, int b, int a) { return this; }
    @Override public VertexConsumer uv(float u, float v) { return this; }
    @Override public VertexConsumer overlayCoords(int x, int y) { return this; }
    @Override public VertexConsumer normal(float x, float y, float z) { return this; }
    @Override public void endVertex() {}
}
