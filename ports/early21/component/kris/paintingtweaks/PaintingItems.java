package kris.paintingtweaks;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.decoration.Painting;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;

public final class PaintingItems {
    public static final ThreadLocal<Painting> PRESERVED = new ThreadLocal<>();

    private PaintingItems() {}

    public static boolean explicit(ItemStack item) {
        return item.has(DataComponents.ENTITY_DATA);
    }

    public static CompoundTag tag(ItemStack item) {
        var data = item.get(DataComponents.ENTITY_DATA);
        return data == null ? null : data.copyTag();
    }

    public static ItemStack preserved(Painting painting) {
        var stack = new ItemStack(Items.PAINTING);
        var tag = new CompoundTag();
        tag.putString("id", "minecraft:painting");
        tag.putString("variant", painting.getVariant().unwrapKey().orElseThrow().location().toString());
        stack.set(DataComponents.ENTITY_DATA, CustomData.of(tag));
        return stack;
    }
}
