package pl.lumen.client.module.combat;

import net.minecraft.world.entity.ai.attributes.Attributes;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.util.*;

public final class Reach extends Module {
    private final Setting.Number entity = add(new Setting.Number("Entity reach", "Attack distance in blocks (vanilla 3.0)", 4.0, 3.0, 6.0, 0.1));
    private final Setting.Number block = add(new Setting.Number("Block reach", "Block interaction distance (vanilla 4.5)", 5.5, 4.5, 8.0, 0.1));

    public Reach() {
        super("reach", "Reach", "Extends interaction range. Works in single-player; on private servers the server must allow it.", Category.COMBAT, true);
    }

    @Override protected void onEnable() {
        listen(Events.Tick.class, e -> apply());
    }

    private void apply() {
        Server.setAttribute(Attributes.ENTITY_INTERACTION_RANGE, entity.get());
        Server.setAttribute(Attributes.BLOCK_INTERACTION_RANGE, block.get());
    }

    @Override protected void onDisable() {
        if (!Mc.inWorld()) return;
        Server.resetAttribute(Attributes.ENTITY_INTERACTION_RANGE);
        Server.resetAttribute(Attributes.BLOCK_INTERACTION_RANGE);
    }
}
