package kris.paintingtweaks.client;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.gizmos.Gizmo;
import net.minecraft.gizmos.GizmoCollector;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.LineGizmo;
import net.minecraft.gizmos.RectGizmo;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.TreeSet;

final class PreviewShape {
    private static final Direction[] SIDES = Direction.values();

    // Keep the flat highlight and rear outline clear of the wall's depth buffer.
    private static final double SURFACE_OFFSET = 1.0 / 1024.0;

    private final List<AABB> boxes;
    private final Direction front;
    private final boolean threeD;
    private final GizmoStyle style;
    private final Vec3 eye;
    private final List<Gizmo> parts = new ArrayList<>();

    PreviewShape(List<AABB> boxes, Direction front, boolean threeD, GizmoStyle style, Vec3 eye) {
        this.boxes = boxes;
        this.front = front;
        this.threeD = threeD;
        this.style = style;
        this.eye = eye;
        var edges = new LinkedHashSet<LineGizmo>();
        for (AABB cell : cells()) {
            for (Direction side : SIDES) {
                if (threeD) {
                    if (!facesCamera(cell, side, eye)) continue;
                    if (boxes.size() > 1 && side.getAxis() != front.getAxis()) {
                        // A shared wall between two filled cells is inside the preview.
                        Vec3 outside = cell.getCenter().with(side.getAxis(), plane(cell, side) + sign(side) * SURFACE_OFFSET);
                        if (boxes.stream().anyMatch(box -> box.contains(outside))) continue;
                    }
                } else if (side != front) continue;

                var rect = RectGizmo.fromCuboidFace(cell.getMinPosition(), cell.getMaxPosition(), side,
                        GizmoStyle.fill(style.fill()));
                if ((style.fill() >>> 24) != 0) parts.add(rect);
                edge(cell, edges, rect.a(), rect.b());
                edge(cell, edges, rect.b(), rect.c());
                edge(cell, edges, rect.c(), rect.d());
                edge(cell, edges, rect.d(), rect.a());
            }
        }
        parts.addAll(edges);
    }

    // No painting fits. Mark the targeted block face with the depth of one canvas.
    static AABB blockedBounds(BlockPos wall, Direction face) {
        var block = new AABB(wall);
        var axis = face.getAxis();
        double back = plane(block, face);
        double front = back + sign(face) / 16.0;
        return new AABB(block.getMinPosition().with(axis, back), block.getMaxPosition().with(axis, front));
    }

    void draw(GizmoCollector gizmos) {
        for (Gizmo part : parts) gizmos.add(part);
    }

    boolean matches(List<AABB> boxes, Direction front, boolean threeD, GizmoStyle style, Vec3 camera) {
        if (this.boxes != boxes || this.front != front || this.threeD != threeD || !this.style.equals(style)) return false;
        // Moving the camera only changes the mesh when it crosses a face plane.
        if (threeD) {
            for (AABB box : boxes) {
                for (Direction side : SIDES) {
                    if (facesCamera(box, side, eye) != facesCamera(box, side, camera)) return false;
                }
            }
        }
        return true;
    }

    private static int sign(Direction side) {
        return side.getAxisDirection().getStep();
    }

    private static double plane(AABB box, Direction side) {
        return sign(side) > 0 ? box.max(side.getAxis()) : box.min(side.getAxis());
    }

    private static boolean facesCamera(AABB box, Direction side, Vec3 eye) {
        return (eye.get(side.getAxis()) - plane(box, side)) * sign(side) > 0;
    }

    // Split tied candidates at their boundaries. The common area gets one
    // translucent fill, while both of the possible paintings keep their outlines.
    private List<AABB> cells() {
        Axis depth = front.getAxis();
        AABB base = boxes.getFirst();
        if (!threeD) {
            double back = plane(base, front.getOpposite()) + sign(front) * SURFACE_OFFSET;
            base = new AABB(base.getMinPosition().with(depth, back), base.getMaxPosition().with(depth, back));
        }
        if (boxes.size() == 1) return List.of(base);

        Axis width = front.getClockWise().getAxis();
        var columns = cuts(boxes, width);
        var rows = cuts(boxes, Axis.Y);
        var cells = new ArrayList<AABB>();
        for (int i = 1; i < columns.size(); i++) {
            for (int j = 1; j < rows.size(); j++) {
                var cell = new AABB(base.getMinPosition().with(width, columns.get(i - 1)).with(Axis.Y, rows.get(j - 1)),
                        base.getMaxPosition().with(width, columns.get(i)).with(Axis.Y, rows.get(j)));
                if (boxes.stream().anyMatch(box -> box.contains(cell.getCenter()))) cells.add(cell);
            }
        }
        return cells;
    }

    private static List<Double> cuts(List<AABB> boxes, Axis axis) {
        var cuts = new TreeSet<Double>();
        for (AABB box : boxes) {
            cuts.add(box.min(axis));
            cuts.add(box.max(axis));
        }
        return List.copyOf(cuts);
    }

    private void edge(AABB cell, LinkedHashSet<LineGizmo> edges, Vec3 a, Vec3 b) {
        if (boxes.size() > 1) {
            var center = cell.getCenter();
            if (boxes.stream().noneMatch(box -> box.contains(center) && onEdge(box, a, b))) return;
        }
        // Adjacent faces traverse their shared edge in opposite directions.
        boolean forward = a.x < b.x || a.y < b.y || a.z < b.z;
        edges.add(new LineGizmo(outlinePoint(forward ? a : b), outlinePoint(forward ? b : a),
                style.stroke(), style.strokeWidth()));
    }

    private Vec3 outlinePoint(Vec3 point) {
        // Keep the fill at full depth. Only lift the rear stroke off the block selection outline.
        if (!threeD) return point;
        double back = plane(boxes.getFirst(), front.getOpposite());
        return point.get(front.getAxis()) == back
                ? point.with(front.getAxis(), back + sign(front) * SURFACE_OFFSET) : point;
    }

    private boolean onEdge(AABB box, Vec3 a, Vec3 b) {
        int boundaries = 0;
        for (Axis axis : Axis.values()) {
            double p = a.get(axis);
            if (p != b.get(axis)) continue;
            if ((!threeD && axis == front.getAxis()) || p == box.min(axis) || p == box.max(axis)) boundaries++;
        }
        return boundaries == 2;
    }
}
