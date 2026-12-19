package pl.lumen.client.module.player;

import java.util.Random;
import net.minecraft.world.InteractionHand;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.util.*;

public final class AntiAfk extends Module {
    private final Setting.Number interval = add(new Setting.Number("Interval (s)", "Seconds between actions", 20, 3, 120, 1));
    private final Setting.Bool look = add(new Setting.Bool("Turn", "Turn slightly", true));
    private final Setting.Bool jump = add(new Setting.Bool("Jump", "Jump", true));
    private final Setting.Bool swing = add(new Setting.Bool("Swing", "Swing the arm", false));
    private final Random random = new Random();
    private int ticks;

    public AntiAfk() {
        super("antiafk", "Anti AFK", "Moves a little now and then so you are not marked away.", Category.PLAYER, false);
    }

    @Override protected void onEnable() {
        ticks = 0;
        listen(Events.Tick.class, e -> {
            var mc = Mc.mc();
            var p = mc.player;
            if (p == null || mc.screen != null) return;
            if (Moves.moving() || mc.options.keyJump.isDown()) { ticks = 0; return; }
            if (++ticks < interval.get() * 20) return;
            ticks = 0;
            if (look.get()) p.setYRot(p.getYRot() + (random.nextBoolean() ? 1 : -1) * (8 + random.nextInt(25)));
            if (jump.get() && p.onGround()) p.jumpFromGround();
            if (swing.get()) p.swing(InteractionHand.MAIN_HAND);
        });
    }
}
