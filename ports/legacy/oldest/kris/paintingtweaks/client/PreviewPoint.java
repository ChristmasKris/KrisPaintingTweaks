package kris.paintingtweaks.client;

import net.minecraft.core.Direction.Axis;
import net.minecraft.world.phys.Vec3;

// Vec3.with arrived after the 1.17 rendering API.
final class PreviewPoint {
    private PreviewPoint() {}

    static Vec3 with(Vec3 point, Axis axis, double coordinate) {
        return new Vec3(axis == Axis.X ? coordinate : point.x,
                        axis == Axis.Y ? coordinate : point.y,
                        axis == Axis.Z ? coordinate : point.z);
    }
}
