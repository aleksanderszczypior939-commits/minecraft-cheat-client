package pl.lumen.client.module.combat;

import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;

public final class Velocity extends Module {
    private final Setting.Number horizontal = add(new Setting.Number("Horizontal %", "Share of horizontal knockback you still receive", 0, 0, 100, 5));
    private final Setting.Number vertical = add(new Setting.Number("Vertical %", "Share of vertical knockback you still receive", 100, 0, 100, 5));

    public Velocity() {
        super("velocity", "Velocity", "Scales the knockback you take.", Category.COMBAT, true);
    }

    double horizontal() { return horizontal.get() / 100.0; }
    double vertical() { return vertical.get() / 100.0; }

    @Override protected void onEnable() { Knockback.velocity = this; }
    @Override protected void onDisable() { if (Knockback.velocity == this) Knockback.velocity = null; }
}
