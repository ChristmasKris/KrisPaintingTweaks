package kris.paintingtweaks.mixin;

import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;

public final class PaintingMixinPlugin implements IMixinConfigPlugin {
    @Override
    public boolean shouldApplyMixin(String target, String mixin) {
        // Skip looking up optional geometry classes on normal installations.
        return !mixin.endsWith(".StreamingPaintingGeometryMixin")
                || PaintingMixinPlugin.class.getClassLoader().getResource(target.replace('.', '/') + ".class") != null;
    }
}
