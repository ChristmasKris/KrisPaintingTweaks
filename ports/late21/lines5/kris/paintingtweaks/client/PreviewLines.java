package kris.paintingtweaks.client;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;

public final class PreviewLines {
    private static MultiBufferSource.BufferSource edges;
    private static float requested;
    private static float drawing;

    private PreviewLines() {}

    static RenderType faces() {
        return RenderType.debugQuads();
    }

    // Debug line strips are always a single physical pixel on some drivers.
    // Batch independent segments with vanilla's wide-line shader instead.
    static void draw(MultiBufferSource.BufferSource buffers, PoseStack.Pose pose, Vec3 eye,
                     PreviewRenderer.LineGizmo edge) {
        requested = edge.width();
        if (edges == null) edges = MultiBufferSource.immediate(new ByteBufferBuilder(16384));
        var out = edges.getBuffer(RenderType.lines());
        Vec3 n = edge.end().subtract(edge.start()).normalize();
        PreviewRenderer.vertex(out, pose, eye, edge.start(), edge.color())
                .setNormal(pose, (float) n.x, (float) n.y, (float) n.z);
        PreviewRenderer.vertex(out, pose, eye, edge.end(), edge.color())
                .setNormal(pose, (float) n.x, (float) n.y, (float) n.z);
    }

    static void finish(MultiBufferSource.BufferSource buffers) {
        if (requested == 0) return;
        buffers.endBatch(faces());
        drawing = requested;
        try {
            edges.endBatch();
        } finally {
            drawing = requested = 0;
        }
    }

    public static float width(float original) {
        return drawing != 0 ? drawing : original;
    }
}
