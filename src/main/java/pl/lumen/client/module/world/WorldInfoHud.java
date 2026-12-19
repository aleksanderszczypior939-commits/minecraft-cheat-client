package pl.lumen.client.module.world;

import java.util.ArrayList;
import java.util.List;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.gfx.Draw;
import pl.lumen.client.gfx.Theme;
import pl.lumen.client.hud.HudModule;
import pl.lumen.client.util.Mc;

public final class WorldInfoHud extends HudModule {
    private final Setting.Bool biome = add(new Setting.Bool("Biome", "", true));
    private final Setting.Bool light = add(new Setting.Bool("Light level", "", true));
    private final Setting.Bool time = add(new Setting.Bool("Time and day", "", true));
    private final Setting.Bool chunk = add(new Setting.Bool("Chunk", "", false));
    private final Setting.Bool weather = add(new Setting.Bool("Weather", "", true));
    private final Setting.Bool speed = add(new Setting.Bool("Speed", "Your speed in blocks per second", true));

    public WorldInfoHud() {
        super("worldinfo", "World Information", "Shows biome, light, time, weather and more.", 0.01, 0.25);
    }

    private List<String[]> rows(boolean preview) {
        List<String[]> r = new ArrayList<>();
        var level = Mc.level();
        var p = Mc.player();
        boolean fake = preview || level == null || p == null;
        if (biome.get()) {
            String name = fake ? "plains" : level.getBiome(p.blockPosition()).unwrapKey().map(k -> k.identifier().getPath()).orElse("unknown");
            r.add(new String[] {"Biome", name.replace('_', ' ')});
        }
        if (light.get()) r.add(new String[] {"Light", fake ? "15" : Integer.toString(level.getMaxLocalRawBrightness(p.blockPosition()))});
        if (time.get()) {
            long t = fake ? 6000 : level.getDayTime();
            long tod = t % 24000, hour = (tod / 1000 + 6) % 24, min = (tod % 1000) * 60 / 1000;
            r.add(new String[] {"Time", String.format("%02d:%02d  day %d", hour, min, t / 24000)});
        }
        if (weather.get()) r.add(new String[] {"Weather", fake ? "clear" : level.isThundering() ? "thunder" : level.isRaining() ? "rain" : "clear"});
        if (chunk.get()) r.add(new String[] {"Chunk", fake ? "8, -21" : p.chunkPosition().x() + ", " + p.chunkPosition().z()});
        if (speed.get()) {
            double bps = fake ? 4.3 : Math.hypot(p.getX() - p.xOld, p.getZ() - p.zOld) * 20;
            r.add(new String[] {"Speed", String.format("%.1f b/s", bps)});
        }
        return r;
    }

    @Override public int width(Draw d, boolean preview) {
        int w = 110;
        for (String[] row : rows(preview)) w = Math.max(w, d.width(row[0]) + d.width(row[1], true) + 36);
        return w;
    }

    @Override public int height(Draw d, boolean preview) { return Math.max(1, rows(preview).size()) * 13 + 8; }

    @Override
    public void draw(Draw d, boolean preview, float partial) {
        int w = width(d, preview);
        panel(d, w, height(d, preview));
        int y = 5;
        for (String[] row : rows(preview)) {
            d.text(row[0], 8, y, Theme.DIM);
            d.right(row[1], w - 8, y, Theme.TEXT, true);
            y += 13;
        }
    }
}
