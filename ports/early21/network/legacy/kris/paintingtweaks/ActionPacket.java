package kris.paintingtweaks;

import net.minecraft.resources.ResourceLocation;

public record ActionPacket(byte flags) {
    public static final ResourceLocation ID = new ResourceLocation(PaintingTweaks.MOD_ID, "actions_v1");
    public static final byte QUERY = -1;
    public static final byte CYCLE = 1, PRESERVE = 2, REPEAT = 4, ALLOW_PAINTING = 8, BRUSH = 16;
}
