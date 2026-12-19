package pl.lumen.client.module.world;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.block.state.BlockState;
import pl.lumen.client.Lumen;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.gfx.Draw;
import pl.lumen.client.gfx.Theme;
import pl.lumen.client.hud.HudModule;
import pl.lumen.client.module.visuals.WaypointsModule;
import pl.lumen.client.util.Mc;

/** A top-down map of the loaded terrain around you, north is up. */
public final class Minimap extends HudModule {
    private static final int SIZE = 128;
    private final Setting.Mode zoom = add(new Setting.Mode("Zoom", "How many blocks the map covers", "64 blocks", "32 blocks", "64 blocks", "128 blocks"));
    private final Setting.Bool showWaypoints = add(new Setting.Bool("Waypoints", "Mark saved waypoints", true));
    private int[] pixels = new int[SIZE * SIZE];
    private int blocksPerPixel = 1;
    private int originX, originZ, ticks;
    private boolean ready;

    public Minimap() {
        super("minimap", "Minimap", "Top-down map of the terrain around you.", 0.995, 0.62);
        zoom.onChange(() -> ready = false);
    }

    private int span() { return Integer.parseInt(zoom.get().split(" ")[0]); }

    @Override protected void onEnable() {
        ready = false;
        listen(Events.Tick.class, e -> { if (ticks++ % 5 == 0) update(); });
        listen(Events.WorldLeave.class, e -> ready = false);
    }

    private void update() {
        var level = Mc.level();
        var p = Mc.player();
        if (level == null || p == null) return;
        int span = span();
        int n = Math.min(SIZE, span);
        blocksPerPixel = Math.max(1, span / SIZE);
        int px = p.getBlockX(), pz = p.getBlockZ();
        originX = px - span / 2;
        originZ = pz - span / 2;
        boolean ceiling = level.dimensionType().hasCeiling();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int[] heights = new int[SIZE * SIZE];
        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++) {
                int x = originX + i * blocksPerPixel, z = originZ + j * blocksPerPixel;
                int color = 0xFF0B0C10;
                int h = 0;
                if (level.hasChunk(x >> 4, z >> 4)) {
                    int y = ceiling ? Math.min(p.getBlockY() + 2, level.getMaxY() - 1) : level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
                    BlockState state = level.getBlockState(pos.set(x, y, z));
                    while (ceiling && state.isAir() && y > level.getMinY()) state = level.getBlockState(pos.set(x, --y, z));
                    while (!ceiling && state.isAir() && y > level.getMinY()) state = level.getBlockState(pos.set(x, --y, z));
                    int rgb = state.getMapColor(level, pos).col;
                    h = y;
                    color = 0xFF000000 | (rgb == 0 ? 0x101216 : rgb);
                }
                heights[j * SIZE + i] = h;
                // simple relief shading against the neighbour to the north
                int above = j > 0 ? heights[(j - 1) * SIZE + i] : h;
                float shade = h > above ? 1.12f : h < above ? 0.82f : 1f;
                pixels[j * SIZE + i] = shade(color, shade);
            }
        }
        ready = true;
    }

    private static int shade(int argb, float f) {
        int r = Math.min(255, Math.round(((argb >> 16) & 0xFF) * f)), g = Math.min(255, Math.round(((argb >> 8) & 0xFF) * f)), b = Math.min(255, Math.round((argb & 0xFF) * f));
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    @Override public int width(Draw d, boolean preview) { return SIZE + 8; }
    @Override public int height(Draw d, boolean preview) { return SIZE + 8; }

    @Override
    public void draw(Draw d, boolean preview, float partial) {
        int w = width(d, preview), h = height(d, preview);
        panel(d, w, h);
        d.clip(4, 4, SIZE, SIZE);
        if (!ready || preview) {
            for (int i = 0; i < SIZE; i += 8) for (int j = 0; j < SIZE; j += 8) d.rect(4 + i, 4 + j, 8, 8, ((i + j) / 8) % 2 == 0 ? 0xFF2F4A2A : 0xFF37562F);
        } else {
            for (int j = 0; j < SIZE; j++) {
                int start = 0;
                for (int i = 1; i <= SIZE; i++) {
                    if (i == SIZE || pixels[j * SIZE + i] != pixels[j * SIZE + start]) {
                        d.rect(4 + start, 4 + j, i - start, 1, pixels[j * SIZE + start]);
                        start = i;
                    }
                }
            }
        }
        var p = Mc.player();
        if (!preview && p != null && ready) {
            if (showWaypoints.get()) {
                for (Waypoints.Waypoint wp : Lumen.waypoints().in(WaypointsModule.worldId(), WaypointsModule.dimensionId())) {
                    int mx = 4 + (wp.x() - originX) / blocksPerPixel, my = 4 + (wp.z() - originZ) / blocksPerPixel;
                    if (mx > 4 && mx < SIZE + 4 && my > 4 && my < SIZE + 4) d.circle(mx, my, 3, wp.color() | 0xFF000000);
                }
            }
            double fx = p.getX() - originX, fz = p.getZ() - originZ;
            int cx = 4 + (int) (fx / blocksPerPixel), cy = 4 + (int) (fz / blocksPerPixel);
            d.circle(cx, cy, 3, 0xFFFFFFFF);
            d.circle(cx, cy, 2, accent());
            double yaw = Math.toRadians(p.getYRot());
            d.circle(cx + (int) Math.round(-Math.sin(yaw) * 6), cy + (int) Math.round(Math.cos(yaw) * 6), 1, 0xFFFFFFFF);
        } else if (preview) {
            d.circle(4 + SIZE / 2, 4 + SIZE / 2, 3, 0xFFFFFFFF);
        }
        d.unclip();
        d.centered("N", w / 2, 6, 0xFFFFFFFF, true);
        d.border(3, 3, SIZE + 2, SIZE + 2, 2, Theme.BORDER);
    }
}
