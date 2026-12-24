package kris.paintingtweaks;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.decoration.Painting;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class PaintingItems {
    public static final ThreadLocal<Painting> PRESERVED = new ThreadLocal<>();

    private PaintingItems() {}

    public static boolean explicit(ItemStack item) {
        return item.getTagElement("EntityTag") != null;
    }

    public static CompoundTag tag(ItemStack item) {
        return item.getTagElement("EntityTag");
    }

    public static ItemStack preserved(Painting painting) {
        var stack = new ItemStack(Items.PAINTING);
        var tag = new CompoundTag();
        tag.putString("id", "minecraft:painting");
        tag.putString("variant", painting.getVariant().unwrapKey().orElseThrow().location().toString());
        stack.addTagElement("EntityTag", tag);
        return stack;
    }
}
