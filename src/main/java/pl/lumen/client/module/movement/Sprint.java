package pl.lumen.client.module.movement;

import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.util.*;

public final class Sprint extends Module {
    private boolean pressedByUs;

    public Sprint() {
        super("sprint", "Sprint", "Sprints automatically while you walk forward.", Category.MOVEMENT, false);
    }

    @Override protected void onEnable() {
        listen(Events.PreTick.class, e -> {
            var mc = Mc.mc();
            if (mc.player == null) return;
            boolean forward = mc.options.keyUp.isDown() && !mc.options.keyShift.isDown();
            if (forward) { mc.options.keySprint.setDown(true); pressedByUs = true; }
            else if (pressedByUs) { mc.options.keySprint.setDown(false); pressedByUs = false; }
        });
    }

    @Override protected void onDisable() {
        if (pressedByUs && Mc.mc().options != null) Mc.mc().options.keySprint.setDown(false);
        pressedByUs = false;
    }
}
