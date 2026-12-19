package pl.lumen.client.mixin;

import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.lumen.client.module.world.XRay;

@Mixin(ModelBlockRenderer.class)
public abstract class ModelBlockRendererMixin {
    /** X-Ray: only chosen blocks get faces, everything else becomes see-through. */
    @Inject(method = "shouldRenderFace", at = @At("HEAD"), cancellable = true)
    private static void lumen$xray(BlockAndTintGetter level, BlockState state, boolean cull, Direction side, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (XRay.isRendering()) cir.setReturnValue(XRay.visible(state));
    }
}
