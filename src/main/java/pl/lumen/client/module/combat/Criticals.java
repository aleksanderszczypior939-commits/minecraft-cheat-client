package pl.lumen.client.module.combat;

import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.util.Mc;

public final class Criticals extends Module {
    private final Setting.Mode mode = add(new Setting.Mode("Mode", "Packet: brief fake hop; Jump: a real small hop", "Packet", "Packet", "Jump"));

    public Criticals() {
        super("criticals", "Criticals", "Turns ground attacks into critical hits.", Category.COMBAT, true);
    }

    @Override protected void onEnable() {
        listen(Events.Attack.class, e -> {
            var p = Mc.player();
            if (p == null || !p.onGround() || p.isInWater() || p.onClimbable() || p.isPassenger() || p.isFallFlying()) return;
            if (mode.is("Packet")) {
                var connection = Mc.mc().getConnection();
                if (connection == null) return;
                double x = p.getX(), y = p.getY(), z = p.getZ();
                connection.send(new ServerboundMovePlayerPacket.Pos(x, y + 0.0625, z, false, false));
                connection.send(new ServerboundMovePlayerPacket.Pos(x, y, z, false, false));
            } else {
                p.jumpFromGround();
            }
        });
    }
}
