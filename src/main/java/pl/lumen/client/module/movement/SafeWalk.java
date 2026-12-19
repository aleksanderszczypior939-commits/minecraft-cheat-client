package pl.lumen.client.module.movement;

import pl.lumen.client.core.*;

public final class SafeWalk extends Module {
    private static volatile boolean active;

    public SafeWalk() {
        super("safewalk", "Safe Walk", "Stops you at block edges without sneaking.", Category.MOVEMENT, true);
    }

    public static boolean isActive() { return active; }

    @Override protected void onEnable() { active = true; }
    @Override protected void onDisable() { active = false; }
}
