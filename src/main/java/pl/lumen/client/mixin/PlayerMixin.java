package pl.lumen.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.lumen.client.module.movement.SafeWalk;

@Mixin(Player.class)
public abstract class PlayerMixin {
    /** The game stops a sneaking player at ledges; SafeWalk applies the same rule while walking. */
    @Inject(method = "isStayingOnGroundSurface", at = @At("HEAD"), cancellable = true)
    private void lumen$safeWalk(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this == Minecraft.getInstance().player && SafeWalk.isActive()) cir.setReturnValue(true);
    }
}
