package pl.lumen.client.mixin;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.lumen.client.Lumen;
import pl.lumen.client.event.Events;

@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {
    @Inject(method = "attack", at = @At("HEAD"))
    private void lumen$attack(Player player, Entity target, CallbackInfo ci) {
        Lumen.bus().post(new Events.Attack(target));
    }

    @Inject(method = "destroyBlock", at = @At("RETURN"))
    private void lumen$destroyed(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue()) Lumen.bus().post(new Events.BlockBreak(pos));
    }
}
