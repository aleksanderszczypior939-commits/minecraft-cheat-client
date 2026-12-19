package pl.lumen.client.module.world;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.util.*;

public final class CaveFinder extends Module {
    private final Setting.Number radius = add(new Setting.Number("Radius", "Horizontal search distance", 20, 8, 40, 2));
    private final Setting.Number depth = add(new Setting.Number("Min depth", "How far below the surface a cave must be", 6, 3, 30, 1));
    private final Setting.Number max = add(new Setting.Number("Max markers", "Nearest markers that are drawn", 250, 20, 800, 10));
    private final Setting.Bool walls = add(new Setting.Bool("Through walls", "", true));
    private final Setting.Color color = add(new Setting.Color("Color", "", 0xFF4ADE80));
    private final List<BlockPos> found = new ArrayList<>();
    private int ticks;

    public CaveFinder() {
        super("cavefinder", "Cave Finder", "Marks walkable cave floors underground.", Category.WORLD, true);
    }

    @Override protected void onEnable() {
        ticks = 0;
        listen(Events.Tick.class, e -> { if (ticks++ % 40 == 0) scan(); });
        listen(Events.Render3D.class, e -> {
            for (BlockPos pos : found) {
                AABB box = new AABB(pos.getX() + 0.15, pos.getY(), pos.getZ() + 0.15, pos.getX() + 0.85, pos.getY() + 0.04, pos.getZ() + 0.85);
                Gizmo3d.box(box, color.get(), 1.5f, Colors.withAlpha(color.get(), 0x60), walls.get());
            }
        });
        listen(Events.WorldLeave.class, e -> found.clear());
    }

    @Override protected void onDisable() { found.clear(); }

    private void scan() {
        var level = Mc.level();
        var me = Mc.player();
        found.clear();
        if (level == null || me == null) return;
        int r = radius.asInt(), px = me.getBlockX(), py = me.getBlockY(), pz = me.getBlockZ();
        int minY = Math.max(level.getMinY() + 1, py - 24), maxY = py + 24;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        List<BlockPos> all = new ArrayList<>();
        for (int x = px - r; x <= px + r; x++) {
            for (int z = pz - r; z <= pz + r; z++) {
                if (!level.hasChunk(x >> 4, z >> 4)) continue;
                int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                int top = Math.min(maxY, surface - depth.asInt());
                for (int y = minY; y <= top; y++) {
                    if (!level.getBlockState(pos.set(x, y, z)).isAir() || !level.getBlockState(pos.set(x, y + 1, z)).isAir()) continue;
                    var below = level.getBlockState(pos.set(x, y - 1, z));
                    if (!below.isAir() && below.blocksMotion() && below.getFluidState().isEmpty()) all.add(new BlockPos(x, y, z));
                }
            }
        }
        all.sort(Comparator.comparingDouble(p -> p.distSqr(me.blockPosition())));
        for (int i = 0; i < Math.min(all.size(), max.asInt()); i++) found.add(all.get(i));
    }
}
