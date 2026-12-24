package kris.paintingtweaks.client;

import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gizmos.GizmoCollector;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.PaintingVariantTags;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.world.entity.decoration.painting.PaintingVariant;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;

public final class PlacementPreview {
    // Level extraction and HUD extraction are consecutive stages of the same client frame.
    public interface LabelSource {
        String krispaintingtweaks$previewLabel();
    }

    private final PreviewSizes sizes = new PreviewSizes();

    private Painting probe;
    private BlockPos lastWall;
    private Direction lastFace;
    private ItemStack lastStack = ItemStack.EMPTY;
    private int lastTick;
    private boolean lastRestricted;
    private String dimensions = "";
    private List<AABB> boxes = List.of();
    private List<AABB> blockedMarker;
    private PreviewShape shape;

    public String extract(Minecraft client, GizmoCollector gizmos) {
        var player = client.player;
        var level = client.level;
        if (level == null || player == null || player.isSpectator() || client.getCameraEntity() != player
                || client.gui.hud.isHidden() || client.gui.screen() != null || client.gui.overlay() != null
                || !(client.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            return "";
        }
        var config = PaintingTweaksConfig.get();
        var stack = player.getMainHandItem();
        if (!stack.is(Items.PAINTING) && config.previewOffhand) stack = player.getOffhandItem();
        if (!stack.is(Items.PAINTING)) return "";

        BlockPos wall = hit.getBlockPos();
        Direction face = hit.getDirection();
        boolean restricted = face.getAxis().isVertical() || hit.isWorldBorderHit()
                || !player.mayUseItemAt(wall.relative(face), face, stack);
        if (restricted && !config.previewInvalid) return "";

        // Update immediately on aim or item changes. Recheck stationary targets once
        // per tick to detect removed supports, frames and other players' paintings.
        boolean changed = !ItemStack.isSameItemSameComponents(stack, lastStack);
        int tick = client.gui.hud.getGuiTicks();
        boolean moved = !wall.equals(lastWall) || face != lastFace;
        if (moved || changed || lastTick != tick || lastRestricted != restricted) {
            if (moved) blockedMarker = null;
            lastRestricted = restricted;
            lastTick = tick;
            lastWall = wall.immutable();
            lastFace = face;
            if (changed) lastStack = stack.copyWithCount(1);
            List<AABB> fits = restricted ? List.of() : candidates(level, wall, face, stack);
            if (!boxes.equals(fits)) {
                boxes = fits;
                StringJoiner label = new StringJoiner(" / ");
                for (AABB box : boxes) {
                    label.add((int) Math.max(box.getXsize(), box.getZsize()) + "\u00d7" + (int) box.getYsize());
                }
                dimensions = label.toString();
            }
        }
        boolean blocked = boxes.isEmpty();
        if (blocked && !config.previewInvalid) return "";
        if (blocked && blockedMarker == null) blockedMarker = List.of(PreviewShape.blockedBounds(wall, face));

        var targets = blocked ? blockedMarker : boxes;
        GizmoStyle style = style(config, blocked ? config.previewInvalidColor : config.previewColor);
        var camera = client.gameRenderer.mainCamera().position();
        if (shape == null || !shape.matches(targets, face, config.preview3D, style, camera)) {
            shape = new PreviewShape(targets, face, config.preview3D, style, camera);
        }
        shape.draw(gizmos);
        return !blocked && config.previewDimensions ? dimensions : "";
    }

    private static GizmoStyle style(PaintingTweaksConfig config, int color) {
        int rgb = color & 0xFFFFFF;
        int stroke = Math.clamp(config.previewOpacity, 1, 100) * 255 / 100;
        int fill = Math.clamp(config.previewFill, 0, 100) * 255 / 100;
        return GizmoStyle.strokeAndFill(stroke << 24 | rgb, Math.clamp(config.previewLineWidth, 1, 8), fill << 24 | rgb);
    }

    // Use vanilla's own bounding box, wall-support, block, world-border and
    // hanging-entity checks. The detached painting never enters the level.
    public List<AABB> candidates(ClientLevel level, BlockPos wall, Direction face, ItemStack stack) {
        if (!stack.is(Items.PAINTING) || face.getAxis().isVertical()) return List.of();
        var registry = level.registryAccess().lookupOrThrow(Registries.PAINTING_VARIANT);
        var fixed = fixedVariant(stack, registry);
        BlockPos anchor = wall.relative(face);
        if (probe != null && probe.level() == level && probe.getDirection() == face) {
            if (!anchor.equals(probe.getPos())) probe.setPos(anchor.getX(), anchor.getY(), anchor.getZ());
        } else {
            probe = null;
        }

        // A tagged fixed painting proves its own eligibility, even when it
        // shares dimensions with another design. Untagged items still need
        // at least one placeable variant to pass vanilla's initial check.
        if (fixed != null && fixed.is(PaintingVariantTags.PLACEABLE)) {
            return fits(level, anchor, face, fixed) ? List.of(probe.getBoundingBox()) : List.of();
        }

        var result = new ArrayList<AABB>();
        int bestArea = 0;
        for (var holder : sizes.prepare(registry, level, wall, face)) {
            var variant = holder.value();
            if (variant.area() < bestArea) break;
            if (!sizes.canFit(variant) || !fits(level, anchor, face, holder)) continue;
            if (fixed != null) {
                return fits(level, anchor, face, fixed) ? List.of(probe.getBoundingBox()) : List.of();
            }
            bestArea = variant.area();
            result.add(probe.getBoundingBox());
        }
        return result;
    }

    private boolean fits(ClientLevel level, BlockPos anchor, Direction face, Holder<PaintingVariant> holder) {
        if (probe == null) probe = new Painting(level, anchor, face, holder);
        else probe.setComponent(DataComponents.PAINTING_VARIANT, holder);
        return probe.survives();
    }

    private static Holder<PaintingVariant> fixedVariant(ItemStack stack, Registry<PaintingVariant> registry) {
        var data = stack.get(DataComponents.ENTITY_DATA);
        if (data != null && data.type() == EntityTypes.PAINTING && data.contains("variant")) {
            var variant = data.copyTagWithoutId().getString("variant").map(Identifier::tryParse).flatMap(registry::get);
            if (variant.isPresent()) return variant.get();
        }
        return stack.get(DataComponents.PAINTING_VARIANT);
    }
}
