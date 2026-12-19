package pl.lumen.client.module.movement;

import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.util.*;

public final class Spider extends Module {
    private final Setting.Number climb = add(new Setting.Number("Climb speed", "Blocks per tick (ladder is 0.12)", 0.2, 0.1, 0.5, 0.01));

    public Spider() {
        super("spider", "Spider", "Climb walls by pushing against them. Single-player and private test servers only.", Category.MOVEMENT, true);
    }

    @Override protected void onEnable() {
        listen(Events.Tick.class, e -> {
            var p = Mc.player();
            if (p == null || p.isSpectator() || p.getAbilities().flying || p.isFallFlying()) return;
            if (p.horizontalCollision && Moves.moving()) {
                var m = p.getDeltaMovement();
                p.setDeltaMovement(m.x, climb.get(), m.z);
                p.resetFallDistance();
            }
        });
    }
}
