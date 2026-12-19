package pl.lumen.client.module.world;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.util.*;

public final class BlockFinder extends Module {
    private final Setting.Text blocks = add(new Setting.Text("Blocks", "Parts of block ids, separated by commas", "diamond_ore,ancient_debris", 120));
    private final Setting.Number range = add(new Setting.Number("Range", "Search distance in blocks", 32, 8, 64, 2));
    private final Setting.Number max = add(new Setting.Number("Max results", "Nearest results that are drawn", 64, 8, 300, 4));
    private final Setting.Bool tracers = add(new Setting.Bool("Tracers", "Draw lines to the results", false));
    private final Setting.Color color = add(new Setting.Color("Color", "", 0xFFFBBF24));
    private final Map<Block, Boolean> cache = new ConcurrentHashMap<>();
    private volatile List<String> terms = List.of();
    private final List<BlockPos> found = new ArrayList<>();
    private int ticks;

    public BlockFinder() {
        super("blockfinder", "Block Finder", "Highlights chosen blocks nearby.", Category.WORLD, true);
        blocks.onChange(this::parse);
        parse();
    }

    private void parse() {
        cache.clear();
        terms = Arrays.stream(blocks.get().toLowerCase().split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    private boolean matches(Block block) {
        return cache.computeIfAbsent(block, b -> {
            String id = BuiltInRegistries.BLOCK.getKey(b).getPath();
            for (String t : terms) if (id.contains(t)) return true;
            return false;
        });
    }

    @Override public void resetSettings() { super.resetSettings(); parse(); }

    @Override protected void onEnable() {
        ticks = 0;
        listen(Events.Tick.class, e -> { if (ticks++ % 20 == 0) scan(); });
        listen(Events.Render3D.class, e -> {
            var me = Mc.player();
            if (me == null) return;
            Vec3 start = me.getEyePosition(e.partialTick()).add(me.getViewVector(e.partialTick()).scale(0.6)).add(0, -0.1, 0);
            for (BlockPos pos : found) {
                Gizmo3d.box(new AABB(pos).inflate(0.002), color.get(), 2f, Colors.withAlpha(color.get(), 0x30), true);
                if (tracers.get()) Gizmo3d.line(start, Vec3.atCenterOf(pos), Colors.fade(color.get(), 0.8f), 1.5f, true);
            }
        });
        listen(Events.WorldLeave.class, e -> found.clear());
    }

    @Override protected void onDisable() { found.clear(); }

    private void scan() {
        var level = Mc.level();
        var me = Mc.player();
        found.clear();
        if (level == null || me == null || terms.isEmpty()) return;
        List<BlockPos> all = new ArrayList<>();
        BlockScan.scan(level, me.blockPosition(), range.asInt(), s -> matches(s.getBlock()), (pos, state) -> all.add(pos.immutable()));
        all.sort(Comparator.comparingDouble(p -> p.distSqr(me.blockPosition())));
        for (int i = 0; i < Math.min(all.size(), max.asInt()); i++) found.add(all.get(i));
    }
}
