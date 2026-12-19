package pl.lumen.client.module.visuals;

import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.gfx.Draw;
import pl.lumen.client.gfx.Theme;
import pl.lumen.client.hud.HudModule;
import pl.lumen.client.util.Mc;

public final class FpsPingHud extends HudModule {
    private final Setting.Bool fps = add(new Setting.Bool("FPS", "", true));
    private final Setting.Bool ping = add(new Setting.Bool("Ping", "", true));
    private final Setting.Bool memory = add(new Setting.Bool("Memory", "Show memory in use", false));

    public FpsPingHud() {
        super("fpshud", "FPS and Ping HUD", "Shows frame rate and network latency.", 0.01, 0.12);
    }

    private String[][] entries(boolean preview) {
        var mc = Mc.mc();
        java.util.List<String[]> out = new java.util.ArrayList<>();
        if (fps.get()) out.add(new String[] {"FPS", preview ? "144" : Integer.toString(mc.getFps())});
        if (ping.get()) {
            String value = "-";
            if (preview) value = "23 ms";
            else if (mc.hasSingleplayerServer()) value = "local";
            else if (mc.getConnection() != null && mc.player != null) {
                var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
                if (info != null) value = info.getLatency() + " ms";
            }
            out.add(new String[] {"Ping", value});
        }
        if (memory.get()) {
            Runtime rt = Runtime.getRuntime();
            out.add(new String[] {"Mem", preview ? "812 MB" : (rt.totalMemory() - rt.freeMemory()) / 1048576 + " MB"});
        }
        return out.toArray(new String[0][]);
    }

    @Override public int width(Draw d, boolean preview) {
        int w = 0;
        for (String[] e : entries(preview)) w += d.width(e[0] + " " + e[1], true) + 14;
        return Math.max(40, w + 6);
    }

    @Override public int height(Draw d, boolean preview) { return 22; }

    @Override
    public void draw(Draw d, boolean preview, float partial) {
        panel(d, width(d, preview), height(d, preview));
        int x = 9;
        for (String[] e : entries(preview)) {
            d.text(e[0], x, 7, Theme.DIM, false);
            int vx = x + d.width(e[0]) + 5;
            d.text(e[1], vx, 7, accent(), true);
            x = vx + d.width(e[1], true) + 14;
        }
    }
}
