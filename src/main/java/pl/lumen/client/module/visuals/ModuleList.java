package pl.lumen.client.module.visuals;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import pl.lumen.client.Lumen;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.gfx.Draw;
import pl.lumen.client.gfx.Theme;
import pl.lumen.client.hud.HudModule;
import pl.lumen.client.util.Mc;

public final class ModuleList extends HudModule {
    private final Setting.Bool suffix = add(new Setting.Bool("Show info", "Append extra info like the current target", true));

    public ModuleList() {
        super("modulelist", "Module List", "Lists all enabled modules.", 0.995, 0.01);
    }

    private List<String> names(boolean preview) {
        List<String> out = new ArrayList<>();
        if (preview) return new ArrayList<>(List.of("KillAura", "Sprint", "Fullbright", "Coordinates HUD"));
        for (Module m : Lumen.modules().all()) {
            if (m.active() && !(m instanceof ModuleList)) out.add(m.name() + (suffix.get() && !m.suffix().isEmpty() ? " " + m.suffix() : ""));
        }
        return out;
    }

    @Override public int width(Draw d, boolean preview) {
        int w = 70;
        for (String n : names(preview)) w = Math.max(w, d.width(n, true) + 18);
        return w;
    }

    @Override public int height(Draw d, boolean preview) { return Math.max(1, names(preview).size()) * 15 + 2; }

    @Override
    public void draw(Draw d, boolean preview, float partial) {
        List<String> names = names(preview);
        names.sort(Comparator.comparingInt((String s) -> -d.width(s, true)));
        int w = width(d, preview), y = 1;
        for (String n : names) {
            int tw = d.width(n, true);
            if (background.get()) d.round(w - tw - 14, y, tw + 14, 14, 4, 0xA0101118);
            d.roundGradient(w - 3, y + 2, 3, 10, 1, Theme.ACCENT, accent());
            d.right(n, w - 8, y + 3, 0xFFFFFFFF, true);
            y += 15;
        }
    }
}
