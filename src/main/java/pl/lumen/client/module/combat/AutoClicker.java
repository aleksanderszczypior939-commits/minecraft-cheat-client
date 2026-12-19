package pl.lumen.client.module.combat;

import java.util.Random;
import net.minecraft.world.phys.HitResult;
import pl.lumen.client.Lumen;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.mixin.MinecraftAccessor;
import pl.lumen.client.util.*;

public final class AutoClicker extends Module {
    private final Setting.Number minCps = add(new Setting.Number("Min CPS", "Slowest click rate", 8, 1, 20, 1));
    private final Setting.Number maxCps = add(new Setting.Number("Max CPS", "Fastest click rate", 12, 1, 20, 1));
    private final Setting.Bool left = add(new Setting.Bool("Left click", "Repeat attacks while the attack key is held", true));
    private final Setting.Bool right = add(new Setting.Bool("Right click", "Repeat use while the use key is held", false));
    private final Setting.Bool blocks = add(new Setting.Bool("Break blocks", "Also click while aiming at a block", false));
    private final Trackers.Clicker leftClicker = new Trackers.Clicker(new Random());
    private final Trackers.Clicker rightClicker = new Trackers.Clicker(new Random());

    public AutoClicker() {
        super("autoclicker", "Auto Clicker", "Repeats clicks at a steady rate while you hold the mouse button.", Category.COMBAT, true);
    }

    @Override protected void onEnable() { listen(Events.Tick.class, e -> tick()); }

    private void tick() {
        var mc = Mc.mc();
        if (!Combat.canInteract()) return;
        long now = Lumen.now();
        MinecraftAccessor acc = (MinecraftAccessor) mc;
        if (left.get() && mc.options.keyAttack.isDown()) {
            boolean onBlock = mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.BLOCK;
            if ((!onBlock || blocks.get()) && leftClicker.ready(now, minCps.get(), maxCps.get())) acc.lumen$startAttack();
        }
        if (right.get() && mc.options.keyUse.isDown() && rightClicker.ready(now, minCps.get(), maxCps.get())) acc.lumen$startUseItem();
    }
}
