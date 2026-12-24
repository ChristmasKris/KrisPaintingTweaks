package kris.paintingtweaks.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import kris.paintingtweaks.client.PlacementPreview;
import kris.paintingtweaks.client.PreviewRenderer;
import kris.paintingtweaks.client.TweakKeys;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
abstract class PlacementPreviewMixin implements PlacementPreview.LabelSource {
    @Unique private PreviewRenderer krispaintingtweaks$renderer;
    @Unique private String krispaintingtweaks$label = "";

    @Override
    public String krispaintingtweaks$previewLabel() {
        return krispaintingtweaks$label;
    }

    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void krispaintingtweaks$begin(CallbackInfo ci) {
        krispaintingtweaks$label = "";
    }

    // The outline hook runs twice. Draw only once, in the first pass.
    @Inject(method = "renderBlockOutline", at = @At("HEAD"))
    private void krispaintingtweaks$preview(net.minecraft.client.Camera camera, MultiBufferSource.BufferSource buffers,
                                            PoseStack poses, boolean translucent, CallbackInfo ci) {
        if (translucent || !TweakKeys.preview()) return;
        if (krispaintingtweaks$renderer == null) krispaintingtweaks$renderer = new PreviewRenderer();
        krispaintingtweaks$label = krispaintingtweaks$renderer.render(Minecraft.getInstance(), buffers, poses);
    }

    @Inject(method = "setLevel", at = @At("HEAD"))
    private void krispaintingtweaks$reset(CallbackInfo ci) {
        krispaintingtweaks$renderer = null;
        krispaintingtweaks$label = "";
    }
}
