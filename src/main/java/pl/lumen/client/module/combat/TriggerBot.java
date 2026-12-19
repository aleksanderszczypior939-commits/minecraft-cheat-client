package pl.lumen.client.module.combat;

import java.util.Random;
import net.minecraft.world.entity.Entity;
import pl.lumen.client.Lumen;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.util.*;

public final class TriggerBot extends Module {
    private final TargetFilter filter = new TargetFilter();
    private final Setting.Number charge = add(new Setting.Number("Min charge", "Weapon charge required before attacking", 0.9, 0.0, 1.0, 0.05));
    private final Setting.Number delay = add(new Setting.Number("Extra delay (ms)", "Random delay added after the weapon is ready", 40, 0, 300, 10));
    private final Random random = new Random();
    private long readyAt;

    public TriggerBot() {
        super("triggerbot", "Trigger Bot", "Attacks the moment your crosshair is on a valid target.", Category.COMBAT, true);
        filter.all().forEach(this::add);
    }

    @Override protected void onEnable() { listen(Events.Tick.class, e -> tick()); }

    private void tick() {
        var mc = Mc.mc();
        if (!Combat.canInteract()) return;
        Entity looked = mc.crosshairPickEntity;
        if (looked == null || !Targets.accepts(looked, filter)) { readyAt = 0; return; }
        if (mc.player.getAttackStrengthScale(0.5f) < charge.get()) return;
        long now = Lumen.now();
        if (readyAt == 0) readyAt = now + (long) (random.nextDouble() * delay.get());
        if (now >= readyAt) {
            Combat.attack(looked, true);
            readyAt = 0;
        }
    }
}
