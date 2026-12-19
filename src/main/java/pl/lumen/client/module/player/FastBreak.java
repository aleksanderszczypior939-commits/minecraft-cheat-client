package pl.lumen.client.module.player;

import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.mixin.MultiPlayerGameModeAccessor;
import pl.lumen.client.util.*;

public final class FastBreak extends Module {
    private final Setting.Bool noDelay = add(new Setting.Bool("No break delay", "Start the next block at once", true));
    private final Setting.Number boost = add(new Setting.Number("Speed boost", "Mining speed multiplier (servers accept up to about 1.4)", 1.3, 1.0, 1.4, 0.05));

    public FastBreak() {
        super("fastbreak", "Fast Break", "Mines blocks faster. Single-player and private test servers only.", Category.PLAYER, true);
    }

    @Override protected void onEnable() {
        listen(Events.Tick.class, e -> {
            var mc = Mc.mc();
            if (mc.player == null || mc.gameMode == null || mc.level == null) return;
            MultiPlayerGameModeAccessor acc = (MultiPlayerGameModeAccessor) mc.gameMode;
            if (noDelay.get()) acc.lumen$setDestroyDelay(0);
            if (boost.get() > 1.0 && mc.gameMode.isDestroying() && mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit) {
                var state = mc.level.getBlockState(hit.getBlockPos());
                float perTick = state.getDestroyProgress(mc.player, mc.level, hit.getBlockPos());
                float progress = acc.lumen$getDestroyProgress();
                if (perTick > 0 && progress < 1f) acc.lumen$setDestroyProgress(Math.min(0.999f, progress + perTick * (boost.asFloat() - 1f)));
            }
        });
    }
}
