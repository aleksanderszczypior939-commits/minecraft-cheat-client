package pl.lumen.client.module.movement;

import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.util.*;

public final class NoFall extends Module {
    private final Setting.Number distance = add(new Setting.Number("Trigger distance", "Fall distance at which the protection starts", 1.5, 0.5, 2.8, 0.1));

    public NoFall() {
        super("nofall", "No Fall", "Prevents fall damage by resetting the fall on the server. Single-player and private test servers only.", Category.MOVEMENT, true);
    }

    @Override protected void onEnable() {
        listen(Events.Tick.class, e -> {
            var p = Mc.player();
            var connection = Mc.mc().getConnection();
            if (p == null || connection == null || p.onGround() || p.isFallFlying() || p.getAbilities().flying || p.isInWater() || p.isPassenger()) return;
            if (p.fallDistance > distance.get() && p.getDeltaMovement().y < 0) {
                connection.send(new ServerboundMovePlayerPacket.StatusOnly(true, p.horizontalCollision));
            }
        });
    }
}
