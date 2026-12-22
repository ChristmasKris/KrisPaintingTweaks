package kris.paintingtweaks.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

// The immediate renderer has no render state. Carry the corners along with this frame's draw calls.
public record FramedMapBuffers(MultiBufferSource delegate, MapLighting lighting) implements MultiBufferSource {
    @Override
    public VertexConsumer getBuffer(RenderType type) {
        return delegate.getBuffer(type);
    }
}
