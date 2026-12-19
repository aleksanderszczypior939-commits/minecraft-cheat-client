package pl.lumen.client.module.movement;

import net.minecraft.world.entity.ai.attributes.Attributes;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.util.*;

public final class Step extends Module {
    private final Setting.Number height = add(new Setting.Number("Height", "Maximum step height in blocks (vanilla 0.6)", 1.25, 0.6, 2.5, 0.05));

    public Step() {
        super("step", "Step", "Lets you walk up taller ledges. Single-player and private test servers only.", Category.MOVEMENT, true);
    }

    @Override protected void onEnable() { listen(Events.Tick.class, e -> Server.setAttribute(Attributes.STEP_HEIGHT, height.get())); }

    @Override protected void onDisable() {
        if (Mc.inWorld()) Server.resetAttribute(Attributes.STEP_HEIGHT);
    }
}
