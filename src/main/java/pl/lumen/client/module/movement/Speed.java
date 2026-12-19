package pl.lumen.client.module.movement;

import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.util.*;

public final class Speed extends Module {
    private final Setting.Mode mode = add(new Setting.Mode("Mode", "Ground: only on the ground; Strafe: also keeps speed in the air", "Strafe", "Ground", "Strafe"));
    private final Setting.Number speed = add(new Setting.Number("Speed", "Horizontal speed in blocks per second (walking is about 4.3)", 9, 4, 30, 0.5));
    private final Setting.Bool hop = add(new Setting.Bool("Bunny hop", "Jump automatically while moving", false));

    public Speed() {
        super("speed", "Speed", "Raises your horizontal speed. Single-player and private test servers only.", Category.MOVEMENT, true);
    }

    @Override protected void onEnable() { listen(Events.PreTick.class, e -> pre()); }

    private void pre() {
        var p = Mc.player();
        if (p == null || p.isSpectator() || p.isFallFlying() || p.isInWater() || p.isInLava() || p.onClimbable() || p.getAbilities().flying) return;
        double[] dir = Moves.direction(p.getYRot());
        if (dir == null) return;
        if (mode.is("Ground") && !p.onGround()) return;
        if (hop.get() && p.onGround() && !p.isShiftKeyDown()) p.jumpFromGround();
        double s = speed.get() / 20.0;
        var m = p.getDeltaMovement();
        p.setDeltaMovement(dir[0] * s, m.y, dir[1] * s);
    }
}
