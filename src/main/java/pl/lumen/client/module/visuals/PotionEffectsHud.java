package pl.lumen.client.module.visuals;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.effect.MobEffectInstance;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.gfx.Draw;
import pl.lumen.client.gfx.Theme;
import pl.lumen.client.hud.HudModule;
import pl.lumen.client.util.Mc;

public final class PotionEffectsHud extends HudModule {
    private record Line(String name, String time, int color) {}

    public PotionEffectsHud() {
        super("potionhud", "Potion Effects HUD", "Lists your active potion effects with time left.", 0.995, 0.3);
    }

    private static String roman(int n) {
        String[] r = {"", " II", " III", " IV", " V", " VI", " VII", " VIII", " IX", " X"};
        return n >= 0 && n < r.length ? r[n] : " " + (n + 1);
    }

    private List<Line> lines(boolean preview) {
        List<Line> out = new ArrayList<>();
        var p = Mc.player();
        if (preview || p == null) {
            out.add(new Line("Speed II", "1:30", 0xFF7CAFC6));
            out.add(new Line("Regeneration", "0:45", 0xFFCD5CAB));
            return out;
        }
        for (MobEffectInstance e : p.getActiveEffects()) {
            int secs = e.getDuration() / 20;
            String time = e.isInfiniteDuration() ? "\u221E" : String.format("%d:%02d", secs / 60, secs % 60);
            out.add(new Line(e.getEffect().value().getDisplayName().getString() + roman(e.getAmplifier()), time, e.getEffect().value().getColor() | 0xFF000000));
        }
        return out;
    }

    @Override public int width(Draw d, boolean preview) {
        int w = 90;
        for (Line l : lines(preview)) w = Math.max(w, d.width(l.name(), false) + d.width(l.time(), false) + 40);
        return w;
    }

    @Override public int height(Draw d, boolean preview) { return Math.max(1, lines(preview).size()) * 16 + 8; }

    @Override
    public void draw(Draw d, boolean preview, float partial) {
        List<Line> lines = lines(preview);
        if (lines.isEmpty()) return;
        int w = width(d, preview);
        panel(d, w, height(d, preview));
        int y = 6;
        for (Line l : lines) {
            d.circle(12, y + 5, 3, l.color());
            d.text(l.name(), 22, y + 1, Theme.TEXT);
            d.right(l.time(), w - 8, y + 1, Theme.DIM, false);
            y += 16;
        }
    }
}
