package pl.lumen.client.module.misc;

import pl.lumen.client.Lumen;
import pl.lumen.client.core.Trackers;
import pl.lumen.client.gfx.Draw;
import pl.lumen.client.gfx.Theme;
import pl.lumen.client.hud.HudModule;

public final class SessionStatsHud extends HudModule {
    public SessionStatsHud() {
        super("sessionstats", "Session Statistics", "Time played, attacks, kills, deaths, blocks broken, distance and damage taken this session.", 0.85, 0.35);
    }

    private String[][] rows(boolean preview) {
        Trackers.Session s = Lumen.session();
        if (preview) return new String[][] {{"Time", "12:34"}, {"Attacks", "48"}, {"Kills", "5"}, {"Deaths", "1"}, {"Blocks", "212"}, {"Distance", "1.8 km"}, {"Damage", "17"}};
        double dist = s.distance;
        return new String[][] {
            {"Time", Trackers.Session.duration(Lumen.now() - s.started)},
            {"Attacks", String.valueOf(s.attacks)}, {"Kills", String.valueOf(s.kills)}, {"Deaths", String.valueOf(s.deaths)},
            {"Blocks", String.valueOf(s.blocksBroken)},
            {"Distance", dist >= 1000 ? String.format("%.2f km", dist / 1000) : String.format("%.0f m", dist)},
            {"Damage", String.valueOf(s.damageTaken)}};
    }

    @Override public int width(Draw d, boolean preview) { return 118; }
    @Override public int height(Draw d, boolean preview) { return 22 + rows(preview).length * 11; }

    @Override
    public void draw(Draw d, boolean preview, float partial) {
        int w = width(d, preview);
        panel(d, w, height(d, preview));
        d.text("Session", 8, 5, accent(), true);
        int y = 19;
        for (String[] r : rows(preview)) {
            d.text(r[0], 8, y, Theme.DIM);
            d.right(r[1], w - 8, y, Theme.TEXT, false);
            y += 11;
        }
    }
}
