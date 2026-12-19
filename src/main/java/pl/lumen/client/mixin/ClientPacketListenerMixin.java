package pl.lumen.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.lumen.client.module.combat.Knockback;

@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
    private Vec3 lumen$before;

    @Inject(method = "handleSetEntityMotion", at = @At("HEAD"), cancellable = true)
    private void lumen$motion(ClientboundSetEntityMotionPacket packet, CallbackInfo ci) {
        var player = Minecraft.getInstance().player;
        if (player == null || packet.getId() != player.getId()) return;
        Vec3 scaled = Knockback.scale(player.getDeltaMovement(), packet.getMovement());
        if (scaled != null) {
            player.setDeltaMovement(scaled);
            ci.cancel();
        }
    }

    @Inject(method = "handleExplosion", at = @At("HEAD"))
    private void lumen$explosionBefore(ClientboundExplodePacket packet, CallbackInfo ci) {
        var player = Minecraft.getInstance().player;
        lumen$before = player == null ? null : player.getDeltaMovement();
    }

    @Inject(method = "handleExplosion", at = @At("TAIL"))
    private void lumen$explosionAfter(ClientboundExplodePacket packet, CallbackInfo ci) {
        var player = Minecraft.getInstance().player;
        if (player == null || lumen$before == null) return;
        Vec3 scaled = Knockback.scale(lumen$before, player.getDeltaMovement());
        if (scaled != null) player.setDeltaMovement(scaled);
        lumen$before = null;
    }
}
