package kris.paintingtweaks.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import kris.paintingtweaks.client.PlacementPreview;
import kris.paintingtweaks.client.PreviewGraphics;
import kris.paintingtweaks.client.TweakKeys;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
abstract class PlacementPreviewMixin implements PlacementPreview.LabelSource {
    @Unique private PlacementPreview krispaintingtweaks$preview;
    @Unique private String krispaintingtweaks$label = "";

    public String krispaintingtweaks$previewLabel() {
        return krispaintingtweaks$label;
    }

    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void krispaintingtweaks$clear(CallbackInfo ci) {
        krispaintingtweaks$label = "";
    }

    @Inject(method = "renderHitOutline", at = @At("TAIL"))
    private void krispaintingtweaks$target(PoseStack poses, VertexConsumer lines, Entity viewer, double x, double y, double z,
                                            BlockPos pos, BlockState state, int outlineColor, CallbackInfo ci) {
        if (!TweakKeys.preview()) return;
        if (krispaintingtweaks$preview == null) krispaintingtweaks$preview = new PlacementPreview();
        var collector = new PreviewGraphics.GizmoCollector(poses.last(), new Vec3(x, y, z));
        krispaintingtweaks$label = krispaintingtweaks$preview.extract(Minecraft.getInstance(), collector);
        collector.finish();
    }

    @Inject(method = "setLevel", at = @At("HEAD"))
    private void krispaintingtweaks$reset(CallbackInfo ci) {
        krispaintingtweaks$preview = null;
        krispaintingtweaks$label = "";
    }
}
