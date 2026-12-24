package kris.paintingtweaks.mixin.client;

import kris.paintingtweaks.client.PlacementPreview;
import kris.paintingtweaks.client.TweakKeys;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.gizmos.SimpleGizmoCollector;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelExtractor.class)
abstract class PlacementPreviewMixin implements PlacementPreview.LabelSource {
    @Shadow @Final private Minecraft minecraft;
    @Shadow @Final private SimpleGizmoCollector mainThreadGizmos;
    @Unique private PlacementPreview krispaintingtweaks$preview;
    @Unique private String krispaintingtweaks$label = "";

    @Override
    public String krispaintingtweaks$previewLabel() {
        return krispaintingtweaks$label;
    }

    @Inject(method = "extractGizmos", at = @At("HEAD"))
    private void krispaintingtweaks$preview(CallbackInfo ci) {
        if (!TweakKeys.preview()) {
            krispaintingtweaks$label = "";
            return;
        }
        if (krispaintingtweaks$preview == null) krispaintingtweaks$preview = new PlacementPreview();
        krispaintingtweaks$label = krispaintingtweaks$preview.extract(minecraft, mainThreadGizmos);
    }

    @Inject(method = "setLevel", at = @At("HEAD"))
    private void krispaintingtweaks$resetPreview(CallbackInfo ci) {
        krispaintingtweaks$preview = null;
        krispaintingtweaks$label = "";
    }
}
