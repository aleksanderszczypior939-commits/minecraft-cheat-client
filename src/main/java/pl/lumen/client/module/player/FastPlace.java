package pl.lumen.client.module.player;

import net.minecraft.world.item.BlockItem;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.mixin.MinecraftAccessor;
import pl.lumen.client.util.*;

public final class FastPlace extends Module {
    private final Setting.Number delay = add(new Setting.Number("Delay (ticks)", "Ticks between placements (vanilla 4)", 0, 0, 4, 1));
    private final Setting.Bool blocksOnly = add(new Setting.Bool("Blocks only", "Only speed up placing blocks", true));

    public FastPlace() {
        super("fastplace", "Fast Place", "Removes the delay between placing blocks.", Category.PLAYER, true);
    }

    @Override protected void onEnable() {
        listen(Events.PreTick.class, e -> {
            var mc = Mc.mc();
            if (mc.player == null) return;
            if (blocksOnly.get() && !(mc.player.getMainHandItem().getItem() instanceof BlockItem)) return;
            ((MinecraftAccessor) mc).lumen$setRightClickDelay(Math.min(delay.asInt(), 4));
        });
    }
}
