package pl.lumen.client.module.combat;

import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;

public final class AntiKnockback extends Module {
    private static volatile boolean pushing;
    private final Setting.Bool push = add(new Setting.Bool("Ignore pushing", "Also ignore pushing by entities and water", true));

    public AntiKnockback() {
        super("antiknockback", "Anti Knockback", "Cancels all knockback, including explosions.", Category.COMBAT, true);
    }

    /** Mixins ask this before letting entities or fluids push the player. */
    public static boolean blocksPushing() { return pushing; }

    @Override protected void onEnable() {
        Knockback.anti = this;
        listen(pl.lumen.client.event.Events.Tick.class, e -> pushing = push.get());
    }

    @Override protected void onDisable() {
        pushing = false;
        if (Knockback.anti == this) Knockback.anti = null;
    }
}
