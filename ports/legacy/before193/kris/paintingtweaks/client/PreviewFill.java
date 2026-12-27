package kris.paintingtweaks.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderType;

// The old renderer has no debugQuads layer. PreviewShape already removes hidden faces.
final class PreviewFill extends RenderType {
    static final PreviewFill INSTANCE = new PreviewFill();

    private PreviewFill() {
        super("painting_preview_fill", DefaultVertexFormat.POSITION_COLOR,
                VertexFormat.Mode.QUADS, 16384, false, false,
                () -> {
                    POSITION_COLOR_SHADER.setupRenderState();
                    TRANSLUCENT_TRANSPARENCY.setupRenderState();
                    LEQUAL_DEPTH_TEST.setupRenderState();
                    NO_CULL.setupRenderState();
                    COLOR_WRITE.setupRenderState();
                },
                () -> {
                    COLOR_WRITE.clearRenderState();
                    NO_CULL.clearRenderState();
                    LEQUAL_DEPTH_TEST.clearRenderState();
                    TRANSLUCENT_TRANSPARENCY.clearRenderState();
                    POSITION_COLOR_SHADER.clearRenderState();
                });
    }
}
