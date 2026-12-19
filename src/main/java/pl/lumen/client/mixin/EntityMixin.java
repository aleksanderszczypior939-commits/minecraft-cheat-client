package pl.lumen.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.lumen.client.module.combat.AntiKnockback;
import pl.lumen.client.module.movement.FreeCam;
import pl.lumen.client.module.visuals.Chams;

@Mixin(Entity.class)
public abstract class EntityMixin {
    private boolean lumen$isLocal() { return (Object) this == Minecraft.getInstance().player; }

    /** Mouse look moves the detached camera instead of the player. */
    @Inject(method = "turn", at = @At("HEAD"), cancellable = true)
    private void lumen$turn(double yaw, double pitch, CallbackInfo ci) {
        if (lumen$isLocal() && FreeCam.cameraActive()) {
            FreeCam.turn(yaw, pitch);
            ci.cancel();
        }
    }

    @Inject(method = "getTeamColor", at = @At("HEAD"), cancellable = true)
    private void lumen$chamsColor(CallbackInfoReturnable<Integer> cir) {
        Integer color = Chams.colorFor((Entity) (Object) this);
        if (color != null) cir.setReturnValue(color);
    }

    @Inject(method = "isPushedByFluid", at = @At("HEAD"), cancellable = true)
    private void lumen$noFluidPush(CallbackInfoReturnable<Boolean> cir) {
        if (lumen$isLocal() && AntiKnockback.blocksPushing()) cir.setReturnValue(false);
    }

    @Inject(method = "push(Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private void lumen$noEntityPush(Entity other, CallbackInfo ci) {
        if (lumen$isLocal() && AntiKnockback.blocksPushing()) ci.cancel();
    }
}
