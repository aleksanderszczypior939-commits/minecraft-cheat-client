package pl.lumen.client.module.combat;

import pl.lumen.client.Lumen;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.gfx.Draw;
import pl.lumen.client.gfx.Theme;
import pl.lumen.client.hud.HudModule;
import pl.lumen.client.util.Mc;

public final class ComboCounter extends HudModule {
    private final Setting.Number timeout = add(new Setting.Number("Timeout (s)", "Pause that ends a combo", 3, 1, 10, 0.5));
    private final Trackers.Combo combo = new Trackers.Combo();
    private float lastHealth = -1;

    public ComboCounter() {
        super("combo", "Combo Counter", "Counts consecutive hits until you are hit or pause.", 0.5, 0.45);
    }

    @Override protected void onEnable() {
        listen(Events.Attack.class, e -> combo.hit(Lumen.now(), (long) (timeout.get() * 1000)));
        listen(Events.Tick.class, e -> {
            var p = Mc.player();
            if (p == null) return;
            if (lastHealth >= 0 && p.getHealth() < lastHealth) combo.damaged();
            lastHealth = p.getHealth();
        });
    }

    @Override public int width(Draw d, boolean preview) { return 92; }
    @Override public int height(Draw d, boolean preview) { return 34; }

    @Override
    public void draw(Draw d, boolean preview, float partial) {
        int count = preview ? 7 : combo.count(Lumen.now(), (long) (timeout.get() * 1000));
        if (count == 0 && !preview) return;
        panel(d, width(d, preview), height(d, preview));
        d.centered(count + " hits", width(d, preview) / 2, 6, accent(), true);
        d.centered("Best " + (preview ? 12 : combo.best()), width(d, preview) / 2, 20, Theme.DIM, false);
    }
}
