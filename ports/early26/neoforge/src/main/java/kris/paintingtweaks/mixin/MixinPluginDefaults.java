package kris.paintingtweaks.mixin;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

// Older NeoForge builds ship Mixin without default implementations of these callbacks.
interface MixinPluginDefaults extends IMixinConfigPlugin {
    @Override
    default void onLoad(String mixinPackage) {}

    @Override
    default String getRefMapperConfig() {
        return null;
    }

    @Override
    default void acceptTargets(Set<String> targets, Set<String> otherTargets) {}

    @Override
    default List<String> getMixins() {
        return null;
    }

    @Override
    default void preApply(String name, ClassNode target, String mixin, IMixinInfo info) {}

    @Override
    default void postApply(String name, ClassNode target, String mixin, IMixinInfo info) {}
}
