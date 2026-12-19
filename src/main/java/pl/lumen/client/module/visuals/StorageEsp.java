package pl.lumen.client.module.visuals;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.gfx.Theme;
import pl.lumen.client.util.*;

public final class StorageEsp extends Module {
    private record Found(BlockPos pos, int color) {}

    private final Setting.Bool chests = add(new Setting.Bool("Chests", "Chests and trapped chests", true));
    private final Setting.Bool ender = add(new Setting.Bool("Ender chests", "", true));
    private final Setting.Bool barrels = add(new Setting.Bool("Barrels", "", true));
    private final Setting.Bool shulkers = add(new Setting.Bool("Shulker boxes", "", true));
    private final Setting.Bool others = add(new Setting.Bool("Hoppers & furnaces", "Hoppers, dispensers, droppers, furnaces", false));
    private final Setting.Number range = add(new Setting.Number("Range", "Maximum distance", 64, 8, 128, 4));
    private final Setting.Number width = add(new Setting.Number("Line width", "", 2.0, 1.0, 5.0, 0.5));
    private final Setting.Bool walls = add(new Setting.Bool("Through walls", "", true));
    private final List<Found> found = new ArrayList<>();
    private int ticks;

    public StorageEsp() {
        super("storageesp", "Storage ESP", "Highlights chests, barrels and other containers.", Category.VISUALS, true);
    }

    @Override protected void onEnable() {
        ticks = 0;
        listen(Events.Tick.class, e -> { if (ticks++ % 10 == 0) scan(); });
        listen(Events.Render3D.class, e -> {
            for (Found f : found) {
                AABB box = new AABB(f.pos()).inflate(0.002);
                Gizmo3d.box(box, f.color(), width.asFloat(), Colors.withAlpha(f.color(), 0x30), walls.get());
            }
        });
        listen(Events.WorldLeave.class, e -> found.clear());
    }

    @Override protected void onDisable() { found.clear(); }

    private int colorFor(BlockEntity be) {
        if (be instanceof EnderChestBlockEntity) return ender.get() ? 0xFFB26BFF : 0;
        if (be instanceof ChestBlockEntity) return chests.get() ? Theme.WARN : 0;
        if (be instanceof BarrelBlockEntity) return barrels.get() ? 0xFFD28B4E : 0;
        if (be instanceof ShulkerBoxBlockEntity) return shulkers.get() ? Theme.ACCENT2 : 0;
        if (be instanceof HopperBlockEntity || be instanceof DispenserBlockEntity || be instanceof AbstractFurnaceBlockEntity) return others.get() ? 0xFF9CA3AF : 0;
        return 0;
    }

    private void scan() {
        var level = Mc.level();
        var me = Mc.player();
        found.clear();
        if (level == null || me == null) return;
        int r = (int) range.get() / 16 + 1;
        int cx = me.getBlockX() >> 4, cz = me.getBlockZ() >> 4;
        double limit = range.get() * range.get();
        for (int x = cx - r; x <= cx + r; x++) {
            for (int z = cz - r; z <= cz + r; z++) {
                ChunkAccess access = level.getChunk(x, z, ChunkStatus.FULL, false);
                if (!(access instanceof LevelChunk chunk)) continue;
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    int c = colorFor(be);
                    if (c != 0 && be.getBlockPos().distToCenterSqr(me.position()) <= limit) found.add(new Found(be.getBlockPos(), c));
                }
            }
        }
    }
}
