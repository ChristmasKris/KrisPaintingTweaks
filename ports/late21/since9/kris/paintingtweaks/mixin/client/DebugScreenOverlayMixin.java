package kris.paintingtweaks.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import kris.paintingtweaks.client.PaintingIdOverlay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;

@Mixin(DebugScreenOverlay.class)
abstract class DebugScreenOverlayMixin {
    // The production client strips the local variable type of the anonymous
    // DebugScreenDisplayer. Use its groups at the point where vanilla lays them out.
    @WrapOperation(method = "render", at = @At(value = "INVOKE",
            target = "Ljava/util/Map;values()Ljava/util/Collection;"))
    private Collection<Collection<String>> krispaintingtweaks$addPaintingId(
            Map<Identifier, Collection<String>> groups, Operation<Collection<Collection<String>>> original) {
        var lines = PaintingIdOverlay.currentLines(Minecraft.getInstance());
        if (!lines.isEmpty()) {
            var id = Identifier.withDefaultNamespace("looking_at_entity");
            groups.computeIfAbsent(id, ignored -> new ArrayList<>()).addAll(lines);
        }
        return original.call(groups);
    }
}
