package pl.lumen.client.module.movement;

import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.phys.Vec3;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.util.*;

public final class Fly extends Module {
    private final Setting.Mode mode = add(new Setting.Mode("Mode", "Abilities: creative-style flight; Velocity: hover and glide directly", "Abilities", "Abilities", "Velocity"));
    private final Setting.Number speed = add(new Setting.Number("Speed", "Horizontal speed in blocks per second", 12, 2, 40, 1));
    private final Setting.Number vertical = add(new Setting.Number("Vertical speed", "Up and down speed (Velocity mode)", 8, 2, 30, 1));
    private final Setting.Bool antiKick = add(new Setting.Bool("Anti-kick", "Dip slightly now and then so servers do not see constant floating (Velocity mode)", true));
    private int ticks;

    public Fly() {
        super("fly", "Fly", "Lets you fly. Single-player and private test servers only.", Category.MOVEMENT, true);
        vertical.visibleWhen(() -> mode.is("Velocity"));
        antiKick.visibleWhen(() -> mode.is("Velocity"));
    }

    @Override protected void onEnable() {
        ticks = 0;
        listen(Events.PreTick.class, e -> pre());
    }

    private void pre() {
        var p = Mc.player();
        if (p == null || p.isSpectator() || p.isFallFlying()) return;
        ticks++;
        if (mode.is("Abilities")) {
            Abilities a = p.getAbilities();
            a.mayfly = true;
            a.setFlyingSpeed((float) (speed.get() * 0.0046));
            if (!a.flying && !p.onGround()) a.flying = true;
            if (ticks % 40 == 1) Server.withOwnPlayer(sp -> { sp.getAbilities().mayfly = true; sp.onUpdateAbilities(); });
        } else {
            var o = Mc.mc().options;
            double[] dir = Moves.direction(p.getYRot());
            double s = speed.get() / 20.0;
            double vy = o.keyJump.isDown() ? vertical.get() / 20.0 : o.keyShift.isDown() ? -vertical.get() / 20.0 : 0;
            if (vy == 0 && antiKick.get() && ticks % 30 == 0) vy = -0.04;
            p.setDeltaMovement(dir == null ? 0 : dir[0] * s, vy, dir == null ? 0 : dir[1] * s);
            p.resetFallDistance();
        }
    }

    @Override protected void onDisable() {
        var p = Mc.player();
        if (p == null) return;
        Abilities a = p.getAbilities();
        boolean keep = p.isCreative() || p.isSpectator();
        a.mayfly = keep;
        if (!keep) a.flying = false;
        a.setFlyingSpeed(0.05f);
        Server.withOwnPlayer(sp -> {
            boolean k = sp.isCreative() || sp.isSpectator();
            sp.getAbilities().mayfly = k;
            if (!k) sp.getAbilities().flying = false;
            sp.onUpdateAbilities();
        });
    }
}
