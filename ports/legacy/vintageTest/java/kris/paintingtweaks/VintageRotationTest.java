package kris.paintingtweaks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.decoration.Painting;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashSet;
import java.util.UUID;

public final class VintageRotationTest {
    private VintageRotationTest() {}

    public static void verify(ServerLevel level, BlockPos anchor) {
        var server = level.getServer();
        var player = UUID.randomUUID();
        var other = UUID.randomUUID();
        var candidates = PaintingRotation.candidates(server, "1x1");
        var seen = new HashSet<String>();
        var probe = new Painting(level, anchor, Direction.NORTH);
        check(candidates.size() > 1, "Missing motives");
        String last = null;
        for (int i = 0; i < candidates.size(); i++) {
            check(PaintingRotation.place(level, player, probe, () -> true), "Simulated placement");
            var history = PaintingRotation.history(server, player).get("1x1");
            last = history.get(history.size() - 1);
            check(seen.add(last), "Design repeated too early");
        }
        check(PaintingRotation.history(server, other).isEmpty(), "Shared player history");
        var before = PaintingRotation.history(server, player);
        check(!PaintingRotation.place(level, player, probe, () -> false), "Failed placement");
        check(before.equals(PaintingRotation.history(server, player)), "Failure changed history");

        SavedData state = RotationStorage.get(server);
        var saved = state.save(new CompoundTag());
        check(PaintingRotation.place(level, other, probe, () -> true), "Second player placement");
        state.load(saved);
        check(before.equals(PaintingRotation.history(server, player))
                && PaintingRotation.history(server, other).isEmpty(), "History save and reload");
        check(PaintingRotation.place(level, player, probe, () -> true), "New cycle");
        check(!last.equals(PaintingRotation.history(server, player).get("1x1").get(0)), "Cycle boundary");
    }

    private static void check(boolean condition, String reason) {
        if (!condition) throw new AssertionError(reason);
    }
}
