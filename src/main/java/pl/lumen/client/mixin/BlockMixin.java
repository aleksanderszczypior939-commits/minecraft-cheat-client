package pl.lumen.client.mixin;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.lumen.client.module.world.XRay;

@Mixin(Block.class)
public abstract class BlockMixin {
    /** X-Ray, second hook: the Fabric renderer (Indigo) decides face culling here instead of in ModelBlockRenderer. */
    @Inject(method = "shouldRenderFace(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/Direction;)Z",
            at = @At("HEAD"), cancellable = true)
    private static void lumen$xray(BlockState state, BlockState neighbor, Direction side, CallbackInfoReturnable<Boolean> cir) {
        if (XRay.isRendering()) cir.setReturnValue(XRay.visible(state));
    }
}
