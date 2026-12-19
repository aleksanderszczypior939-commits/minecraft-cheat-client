package pl.lumen.client.module.player;

import net.minecraft.client.gui.screens.DeathScreen;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.util.*;

public final class AutoRespawn extends Module {
    private final Setting.Number delay = add(new Setting.Number("Delay (ticks)", "Wait before respawning", 10, 0, 60, 1));
    private int waited;

    public AutoRespawn() {
        super("autorespawn", "Auto Respawn", "Respawns for you when you die.", Category.PLAYER, false);
    }

    @Override protected void onEnable() {
        waited = 0;
        listen(Events.Tick.class, e -> {
            var mc = Mc.mc();
            if (mc.screen instanceof DeathScreen && mc.player != null) {
                if (++waited >= delay.get()) {
                    mc.player.respawn();
                    mc.setScreen(null);
                    waited = 0;
                }
            } else waited = 0;
        });
    }
}
