package kris.paintingtweaks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.Registry;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.Motive;
import net.minecraft.world.entity.decoration.Painting;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

// Before 1.19 vanilla stored motives in a static registry and only sent the
// selected design to clients in the initial spawn packet.
public final class MotiveAccess {
    private MotiveAccess() {}

    public record Design(Motive value) {
        public Optional<ResourceKey<Motive>> unwrapKey() { return Registry.MOTIVE.getResourceKey(value); }
        public boolean isBound() { return true; }
    }

    public static final List<Design> ALL = Registry.MOTIVE.stream().map(Design::new).toList();
    private static final Map<Motive, Design> BY_MOTIVE = ALL.stream().collect(Collectors.toMap(Design::value, design -> design));

    public static Optional<Design> find(ResourceLocation id) {
        return Registry.MOTIVE.getOptional(id).map(BY_MOTIVE::get);
    }

    public static Design current(Painting painting) {
        return BY_MOTIVE.get(painting.motive);
    }

    public static void set(Painting painting, Design holder) {
        painting.motive = holder.value();
        if (painting instanceof Probe probe) probe.refresh();
    }

    public static void sync(Painting painting) {
        var tracker = ((ServerLevel) painting.level).getChunkSource();
        tracker.broadcast(painting, new ClientboundRemoveEntitiesPacket(painting.getId()));
        tracker.broadcast(painting, painting.getAddEntityPacket());
        tracker.broadcast(painting, new ClientboundSetEntityDataPacket(painting.getId(), painting.getEntityData(), true));
    }

    // The vanilla wall constructor scans every motive. A preview checks
    // a known size, so only initialize its position and bounding box.
    public static final class Probe extends Painting {
        public Probe(Level level, BlockPos anchor, Direction face, Design variant) {
            super(EntityType.PAINTING, level);
            pos = anchor;
            motive = variant.value();
            setDirection(face);
        }

        private void refresh() {
            recalculateBoundingBox();
        }
    }
}
