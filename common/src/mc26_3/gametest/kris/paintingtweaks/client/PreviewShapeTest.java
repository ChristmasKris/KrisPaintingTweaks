package kris.paintingtweaks.client;

import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gizmos.GizmoCollector;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.LineGizmo;
import net.minecraft.gizmos.RectGizmo;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

public final class PreviewShapeTest {
    private static final GizmoStyle STYLE = GizmoStyle.strokeAndFill(0x80FFFF00, 2, 0x30FFFF00);

    public static void verify(Direction face, List<AABB> single, List<AABB> tied) {
        var box = single.getFirst();
        var normal = face.getUnitVec3();
        var front = box.getCenter().add(normal.scale(3));
        var rear = box.getCenter().subtract(normal.scale(3));
        var corner = front.add(face.getClockWise().getUnitVec3().scale(3)).add(0, 3, 0);

        var shape = new PreviewShape(single, face, true, STYLE, front);
        var headOn = checkParts(shape, 1, 4).getFirst();
        var behind = checkParts(new PreviewShape(single, face, true, STYLE, rear), 1, 4).getFirst();
        double depth = headOn.a().subtract(behind.a()).dot(normal);
        check(depth == 1.0 / 16, "Painting thickness " + face);
        check(shape.matches(single, face, true, STYLE, front.add(0, 0.25, 0)), "Reusing preview");
        check(!shape.matches(single, face, true, STYLE, corner), "Moving past an edge");
        check(!shape.matches(single, face, false, STYLE, front), "Changing shape");
        checkParts(new PreviewShape(single, face, true, STYLE, corner), 3, 9);
        var transparent = GizmoStyle.strokeAndFill(STYLE.stroke(), 2, 0x00FF6868);
        checkParts(new PreviewShape(single, face, true, transparent, corner), 0, 9);
        checkParts(new PreviewShape(single, face, false, transparent, corner), 0, 4);

        var flat = checkParts(new PreviewShape(single, face, false, STYLE, corner), 1, 4).getFirst();
        double gap = flat.a().subtract(behind.a()).dot(normal);
        check(gap > 0 && gap <= 1.0 / 1024, "Wall surface gap " + face);

        // These two possible paintings share a square. Its fill and each stroke appear once.
        for (boolean threeD : new boolean[]{false, true}) {
            var eye = tied.getFirst().intersect(tied.getLast()).getCenter().add(normal.scale(3));
            var quads = checkParts(new PreviewShape(tied, face, threeD, STYLE, eye), 3, 10);
            double area = 0;
            for (var q : quads) area += q.a().distanceTo(q.b()) * q.b().distanceTo(q.c());
            check(area == 3, "Overlapping previews " + face);
        }
    }

    public static void verifyBlocked(Minecraft client) {
        var preview = new PlacementPreview();
        var settings = PaintingTweaksConfig.get();
        var previousHit = client.hitResult;
        var previousStack = client.player.getMainHandItem();
        boolean show = settings.previewInvalid;
        boolean depth = settings.preview3D;
        int fill = settings.previewFill;
        try {
            client.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.PAINTING));
            settings.previewFill = 30;
            var eye = client.gameRenderer.mainCamera().position();
            for (Direction face : Direction.values()) {
                // Look at the front and one side. Simulate a blocked face without editing the world.
                var sideways = face.getAxis() == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
                var wall = BlockPos.containing(eye.subtract(face.getUnitVec3().scale(2))).relative(sideways, 2);
                var normal = face.getUnitVec3();
                var surface = Vec3.atCenterOf(wall).add(normal.scale(0.5));
                client.hitResult = new BlockHitResult(surface, face, wall, false).hitBorder();
                for (boolean threeD : new boolean[]{true, false}) {
                    settings.preview3D = threeD;
                    settings.previewInvalid = true;
                    var quads = new ArrayList<RectGizmo>();
                    String label = preview.extract(client, part -> {
                        if (part instanceof RectGizmo rect) quads.add(rect);
                        return GizmoCollector.IGNORED;
                    });
                    check(label.isEmpty(), "Size on blocked placement");
                    check(quads.size() == (threeD ? 2 : 1), "Blocked preview faces " + face);
                    double farthest = 0;
                    for (var quad : quads) {
                        check((quad.style().fill() & 0xFFFFFF) == settings.previewInvalidColor, "Blocked color");
                        for (var point : List.of(quad.a(), quad.b(), quad.c(), quad.d())) {
                            double distance = point.subtract(surface).dot(normal);
                            check(distance >= 0, "Blocked marker inside block " + face);
                            farthest = Math.max(farthest, distance);
                        }
                    }
                    check(threeD ? farthest == 1.0 / 16 : farthest > 0 && farthest <= 1.0 / 1024,
                            "Blocked preview depth " + face);
                    settings.previewInvalid = false;
                    preview.extract(client, part -> { throw new AssertionError("Hidden blocked marker"); });
                }
            }
        } finally {
            client.hitResult = previousHit;
            client.player.setItemInHand(InteractionHand.MAIN_HAND, previousStack);
            settings.previewInvalid = show;
            settings.preview3D = depth;
            settings.previewFill = fill;
        }
    }

    private static List<RectGizmo> checkParts(PreviewShape shape, int fills, int lines) {
        var faces = new ArrayList<RectGizmo>();
        var edges = new HashSet<LineGizmo>();
        shape.draw(part -> {
            if (part instanceof RectGizmo rect) {
                check(rect.style().fill() == STYLE.fill() && !rect.style().hasStroke(), "Fill style");
                faces.add(rect);
            } else if (part instanceof LineGizmo line) {
                check(edges.add(line), "Duplicate outline");
            }
            return GizmoCollector.IGNORED;
        });
        check(faces.size() == fills && edges.size() == lines, "Faces " + faces.size() + ", edges " + edges.size());
        return faces;
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
