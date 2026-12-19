package pl.lumen.client.module.world;

import net.minecraft.world.phys.AABB;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.gfx.Theme;
import pl.lumen.client.util.*;

public final class ChunkBorders extends Module {
    private final Setting.Number radius = add(new Setting.Number("Radius", "Chunks shown around you", 1, 0, 4, 1));
    private final Setting.Bool sections = add(new Setting.Bool("Section planes", "Show 16-block height planes in your chunk", true));
    private final Setting.Number width = add(new Setting.Number("Line width", "", 2.0, 1.0, 5.0, 0.5));
    private final Setting.Color color = add(new Setting.Color("Color", "", 0xFFFBBF24));

    public ChunkBorders() {
        super("chunkborders", "Chunk Borders", "Draws the borders of chunks around you.", Category.WORLD, false);
    }

    @Override protected void onEnable() {
        listen(Events.Render3D.class, e -> {
            var level = Mc.level();
            var me = Mc.player();
            if (level == null || me == null) return;
            int cx = me.getBlockX() >> 4, cz = me.getBlockZ() >> 4, r = radius.asInt();
            double minY = level.getMinY(), maxY = level.getMaxY();
            for (int x = cx - r; x <= cx + r; x++) {
                for (int z = cz - r; z <= cz + r; z++) {
                    boolean own = x == cx && z == cz;
                    AABB box = new AABB(x * 16.0, minY, z * 16.0, x * 16.0 + 16, maxY, z * 16.0 + 16);
                    Gizmo3d.box(box, own ? color.get() : Colors.fade(color.get(), 0.45f), width.asFloat(), 0, false);
                }
            }
            if (sections.get()) {
                int sy = Math.floorDiv(me.getBlockY(), 16) * 16;
                for (int dy = -16; dy <= 32; dy += 16) {
                    AABB plane = new AABB(cx * 16.0, sy + dy, cz * 16.0, cx * 16.0 + 16, sy + dy, cz * 16.0 + 16);
                    Gizmo3d.box(plane, dy == 0 ? Theme.ACCENT2 : Colors.fade(Theme.ACCENT2, 0.5f), 1.5f, 0, false);
                }
            }
        });
    }
}
