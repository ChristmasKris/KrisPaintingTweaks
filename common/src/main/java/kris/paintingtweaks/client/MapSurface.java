package kris.paintingtweaks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector.CustomGeometryRenderer;

// Preserve the vanilla map's geometry and UVs, changing only the four light values.
public record MapSurface(MapLighting light) implements CustomGeometryRenderer {
    @Override
    public void render(PoseStack.Pose pose, VertexConsumer buffer) {
        buffer.addVertex(pose, 0, 128, -0.01f).setColor(-1).setUv(0, 1).setLight(light.bottomLeft());
        buffer.addVertex(pose, 128, 128, -0.01f).setColor(-1).setUv(1, 1).setLight(light.bottomRight());
        buffer.addVertex(pose, 128, 0, -0.01f).setColor(-1).setUv(1, 0).setLight(light.topRight());
        buffer.addVertex(pose, 0, 0, -0.01f).setColor(-1).setUv(0, 0).setLight(light.topLeft());
    }
}
