package dev.velo.mc.mixin;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import dev.velo.mc.MotionBlur;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Blends the world with the previous frame before the HUD is drawn. Adapted from NovaBlur (MIT). */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Shadow @Final private Minecraft minecraft;
    @Shadow @Final private RenderTarget mainRenderTarget;
    @Shadow @Final private CrossFrameResourcePool resourcePool;

    @Inject(method = "render", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;doEntityOutline()V", shift = At.Shift.AFTER))
    private void veloclient$blur(DeltaTracker deltaTracker, boolean advanceGameTime, CallbackInfo ci) {
        int level = MotionBlur.level();
        if (level <= 0) return;
        PostChain chain = this.minecraft.getShaderManager().getPostChain(
                Identifier.fromNamespaceAndPath("veloclient", "blur_" + level), LevelTargetBundle.MAIN_TARGETS);
        if (chain != null) chain.process(this.mainRenderTarget, this.resourcePool);
    }
}
