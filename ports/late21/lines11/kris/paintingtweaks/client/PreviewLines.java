package kris.paintingtweaks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.Vec3;

final class PreviewLines {
    static RenderType faces() {
        return RenderTypes.debugQuads();
    }

    static void draw(MultiBufferSource.BufferSource buffers, PoseStack.Pose pose, Vec3 eye,
                     PreviewRenderer.LineGizmo edge) {
        var out = buffers.getBuffer(RenderTypes.linesTranslucent());
        Vec3 n = edge.end().subtract(edge.start()).normalize();
        PreviewRenderer.vertex(out, pose, eye, edge.start(), edge.color())
                .setNormal(pose, (float) n.x, (float) n.y, (float) n.z).setLineWidth(edge.width());
        PreviewRenderer.vertex(out, pose, eye, edge.end(), edge.color())
                .setNormal(pose, (float) n.x, (float) n.y, (float) n.z).setLineWidth(edge.width());
    }
}
