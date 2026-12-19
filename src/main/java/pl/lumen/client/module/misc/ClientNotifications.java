package pl.lumen.client.module.misc;

import java.util.List;
import pl.lumen.client.Lumen;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.gfx.Draw;
import pl.lumen.client.gfx.Theme;

/** Draws the toast notifications of the client (module toggles, warnings, errors). */
public final class ClientNotifications extends Module {
    private static ClientNotifications instance;

    public ClientNotifications() {
        super("notifications", "Client Notifications", "Shows toast messages in the top-right corner.", Category.MISC, false);
        instance = this;
    }

    @Override public boolean enabledByDefault() { return true; }

    public static void draw(Draw d, int screenW, int screenH) {
        if (instance == null || !instance.active()) return;
        List<Notifications.Note> notes = Lumen.notifications().visible(Lumen.now());
        int y = 8;
        for (Notifications.Note n : notes) {
            long age = Lumen.now() - n.created();
            long left = n.durationMs() - age;
            float in = Math.min(1f, age / 180f);
            float out = Math.min(1f, left / 250f);
            float a = Math.max(0f, Math.min(in, out));
            int w = Math.max(150, Math.max(d.width(n.title(), true), d.width(n.message())) + 30);
            int h = 34;
            int x = screenW - w - 8 + Math.round((1f - in) * 40f);
            int color = switch (n.kind()) {
                case ON -> Theme.OK;
                case OFF -> Theme.DIM;
                case WARNING -> 0xFFE0B040;
                case ERROR -> Theme.DANGER;
                default -> Theme.ACCENT;
            };
            float old = d.alpha;
            d.alpha = old * a;
            d.shadow(x, y, w, h, 6, 6, 0x60000000);
            d.round(x, y, w, h, 6, 0xE0101118);
            d.border(x, y, w, h, 6, 0x30FFFFFF);
            d.round(x + 6, y + 8, 3, h - 16, 1, color);
            d.text(d.fit(n.title(), w - 26, true), x + 16, y + 6, Theme.TEXT, true);
            d.text(d.fit(n.message(), w - 26, false), x + 16, y + 19, Theme.DIM);
            d.alpha = old;
            y += h + 6;
        }
    }
}
