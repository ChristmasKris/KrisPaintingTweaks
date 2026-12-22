package kris.paintingtweaks.mixin.client;

import kris.paintingtweaks.client.MapLighting;
import net.minecraft.client.renderer.state.MapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(MapRenderState.class)
abstract class MapRenderStateMixin implements MapLighting.Access {
    @Unique private MapLighting krispaintingtweaks$lighting;

    @Override
    public MapLighting krispaintingtweaks$getLighting() {
        return krispaintingtweaks$lighting;
    }

    @Override
    public void krispaintingtweaks$setLighting(MapLighting lighting) {
        krispaintingtweaks$lighting = lighting;
    }
}
