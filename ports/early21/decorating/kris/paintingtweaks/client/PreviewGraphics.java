package kris.paintingtweaks.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

// Cached quads and independent segments share the current preview's geometry.
// Use a separate batch so this does not flush an unfinished vanilla block outline.
public final class PreviewGraphics {
    private static final MultiBufferSource.BufferSource BUFFERS =
            MultiBufferSource.immediate(new ByteBufferBuilder(16384));
    private static final RenderType[] LINES = new RenderType[9];

    private PreviewGraphics() {}

    public record GizmoStyle(int stroke, int strokeWidth, int fill) {
        static GizmoStyle strokeAndFill(int stroke, int width, int fill) {
            return new GizmoStyle(stroke, width, fill);
        }

        static GizmoStyle fill(int color) {
            return new GizmoStyle(0, 0, color);
        }
    }

    interface Gizmo {
        void draw(PoseStack.Pose pose, Vec3 eye);
    }

    public record GizmoCollector(PoseStack.Pose pose, Vec3 eye) {
        void add(Gizmo part) {
            part.draw(pose, eye);
        }
        public void finish() {
            BUFFERS.endBatch();
        }
    }

    record RectGizmo(Vec3 a, Vec3 b, Vec3 c, Vec3 d, GizmoStyle style) implements Gizmo {
        static RectGizmo fromCuboidFace(Vec3 low, Vec3 high, Direction normal, GizmoStyle style) {
            Direction.Axis depth = normal.getAxis();
            Direction.Axis horizontal = switch (depth) {
                case X -> Direction.Axis.Y;
                case Y -> Direction.Axis.Z;
                case Z -> Direction.Axis.X;
            };
            boolean positive = normal.getAxisDirection().getStep() > 0;
            double plane = (positive ? high : low).get(depth);
            var a = low.with(depth, plane);
            var c = high.with(depth, plane);
            var b = a.with(horizontal, high.get(horizontal));
            var d = c.with(horizontal, low.get(horizontal));
            return positive ? new RectGizmo(a, b, c, d, style) : new RectGizmo(a, d, c, b, style);
        }

        public void draw(PoseStack.Pose pose, Vec3 eye) {
            var buffer = BUFFERS.getBuffer(RenderType.debugQuads());
            vertex(buffer, pose, eye, a, style.fill());
            vertex(buffer, pose, eye, b, style.fill());
            vertex(buffer, pose, eye, c, style.fill());
            vertex(buffer, pose, eye, d, style.fill());
        }

        private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, Vec3 eye, Vec3 p, int argb) {
            buffer.addVertex(pose.pose(), (float)(p.x-eye.x), (float)(p.y-eye.y), (float)(p.z-eye.z)).setColor(argb);
        }
    }

    private static final class PreviewLines extends RenderType {
        PreviewLines(int width) {
            super("painting_preview_" + width, DefaultVertexFormat.POSITION_COLOR_NORMAL,
                    VertexFormat.Mode.LINES, 16384, false, false,
                    () -> { RenderType.lines().setupRenderState(); RenderSystem.lineWidth(width); },
                    () -> { RenderType.lines().clearRenderState(); RenderSystem.lineWidth(1); });
        }
    }

    record LineGizmo(Vec3 a, Vec3 b, int color, int width) implements Gizmo {
        public void draw(PoseStack.Pose pose, Vec3 eye) {
            if (LINES[width] == null) LINES[width] = new PreviewLines(width);
            var buffer = BUFFERS.getBuffer(LINES[width]);
            var normal = b.subtract(a).normalize();
            vertex(buffer, pose, eye, a, color, (float) normal.x, (float) normal.y, (float) normal.z);
            vertex(buffer, pose, eye, b, color, (float) normal.x, (float) normal.y, (float) normal.z);
        }

        private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, Vec3 eye, Vec3 p,
                                   int argb, float nx, float ny, float nz) {
            buffer.addVertex(pose.pose(), (float)(p.x-eye.x), (float)(p.y-eye.y), (float)(p.z-eye.z))
                    .setColor(argb).setNormal(pose, nx, ny, nz);
        }
    }
}
