package pl.lumen.client.module.visuals;

import pl.lumen.client.Lumen;
import pl.lumen.client.gfx.Draw;
import pl.lumen.client.gfx.Theme;
import pl.lumen.client.hud.HudModule;

public final class Watermark extends HudModule {
    public Watermark() {
        super("watermark", "Watermark", "Shows the client name.", 0.01, 0.93);
    }

    @Override public int width(Draw d, boolean preview) { return d.width("Lumen", true) + d.width("MC " + Lumen.TARGET_MINECRAFT) + 36; }
    @Override public int height(Draw d, boolean preview) { return 22; }

    @Override
    public void draw(Draw d, boolean preview, float partial) {
        panel(d, width(d, preview), height(d, preview));
        d.roundGradient(7, 6, 10, 10, 3, Theme.ACCENT, accent());
        d.text("Lumen", 23, 7, 0xFFFFFFFF, true);
        d.text("MC " + Lumen.TARGET_MINECRAFT, 23 + d.width("Lumen", true) + 6, 7, Theme.DIM);
    }
}
