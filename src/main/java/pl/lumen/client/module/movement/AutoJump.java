package pl.lumen.client.module.movement;

import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.util.*;

public final class AutoJump extends Module {
    private final Setting.Bool sprintOnly = add(new Setting.Bool("Only while sprinting", "Jump only when sprinting", false));

    public AutoJump() {
        super("autojump", "Auto Jump", "Jumps automatically while you move.", Category.MOVEMENT, false);
    }

    @Override protected void onEnable() {
        listen(Events.PreTick.class, e -> {
            var p = Mc.player();
            if (p == null || Mc.mc().screen != null || !p.onGround() || p.isShiftKeyDown() || p.isInWater() || p.isSpectator()) return;
            if (Moves.moving() && (!sprintOnly.get() || p.isSprinting())) p.jumpFromGround();
        });
    }
}
