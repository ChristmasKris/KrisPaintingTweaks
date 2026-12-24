package kris.paintingtweaks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.phys.Vec3;

// Adapter for the shared visible-face and edge calculation on older level renderers.
public final class PreviewRenderer {
    public interface Gizmo {}
    @FunctionalInterface
    public interface GizmoCollector {
        boolean IGNORED = false;
        boolean add(Gizmo part);
    }

    public record GizmoStyle(int stroke, float strokeWidth, int fill) {
        public static GizmoStyle strokeAndFill(int stroke, float width, int fill) {
            return new GizmoStyle(stroke, width, fill);
        }

        static GizmoStyle fill(int fill) {
            return new GizmoStyle(0, 0, fill);
        }

        public boolean hasStroke() {
            return stroke != 0;
        }
    }

    public record LineGizmo(Vec3 start, Vec3 end, int color, float width) implements Gizmo {}

    public record RectGizmo(Vec3 a, Vec3 b, Vec3 c, Vec3 d, GizmoStyle style) implements Gizmo {
        static RectGizmo fromCuboidFace(Vec3 min, Vec3 max, Direction face, GizmoStyle style) {
            Axis normal = face.getAxis();
            Axis u = switch (normal) { case X -> Axis.Y; case Y -> Axis.Z; case Z -> Axis.X; };
            Axis v = switch (normal) { case X -> Axis.Z; case Y -> Axis.X; case Z -> Axis.Y; };
            boolean positive = face.getAxisDirection() == Direction.AxisDirection.POSITIVE;
            Vec3 a = min.with(normal, (positive ? max : min).get(normal));
            Vec3 c = max.with(normal, a.get(normal));
            Vec3 b = a.with(u, max.get(u));
            Vec3 d = a.with(v, max.get(v));
            return positive ? new RectGizmo(a, b, c, d, style) : new RectGizmo(a, d, c, b, style);
        }
    }

    private final PlacementPreview preview = new PlacementPreview();

    public String render(Minecraft mc, MultiBufferSource.BufferSource buffers, PoseStack poses) {
        Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
        var pose = poses.last();
        String label = preview.extract(mc, part -> {
            if (part instanceof RectGizmo face) {
                var out = buffers.getBuffer(PreviewLines.faces());
                int color = face.style().fill();
                vertex(out, pose, eye, face.a(), color);
                vertex(out, pose, eye, face.b(), color);
                vertex(out, pose, eye, face.c(), color);
                vertex(out, pose, eye, face.d(), color);
            } else if (part instanceof LineGizmo edge) {
                PreviewLines.draw(buffers, pose, eye, edge);
            }
            return true;
        });
        PreviewLines.finish(buffers);
        return label;
    }

    static VertexConsumer vertex(VertexConsumer out, PoseStack.Pose pose, Vec3 eye, Vec3 point, int color) {
        return out.addVertex(pose, (float) (point.x - eye.x), (float) (point.y - eye.y),
                (float) (point.z - eye.z)).setColor(color);
    }
}
