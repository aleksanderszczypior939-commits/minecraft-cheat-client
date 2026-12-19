package pl.lumen.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.HashMap;
import java.util.Map;
import pl.lumen.client.core.Colors;
import pl.lumen.client.core.Setting;
import pl.lumen.client.gfx.Draw;
import pl.lumen.client.gfx.Theme;

/** Reusable controls. Each one draws itself and registers its own mouse handling. */
public final class Widgets {
    private Widgets() {}

    public static final int ROW_BOOL = 24, ROW_NUMBER = 32, ROW_MODE = 26, ROW_COLOR = 26, ROW_TEXT = 30;
    public static final int OPTION_H = 18, PICKER_H = 106;

    public static void toggle(Ui ui, Object key, int x, int y, boolean on, Runnable click) {
        Draw d = ui.d;
        float t = ui.anim(key, on ? 1f : 0f, 18f);
        int w = 30, h = 16;
        d.round(x, y, w, h, 8, Colors.mix(Theme.TRACK, Theme.ACCENT, t));
        if (t > 0.02f) d.roundGradientH(x, y, w, h, 8, Colors.fade(Theme.ACCENT, t), Colors.fade(Theme.ACCENT2, t));
        int kx = x + 2 + Math.round(t * (w - h));
        d.circle(kx + 6, y + 8, 6, Colors.mix(0xFFB8BCD0, 0xFFFFFFFF, t));
        ui.hit(x - 2, y - 2, w + 4, h + 4, b -> { if (b != 0) return false; click.run(); return true; });
    }

    /** style: 0 neutral, 1 accent, 2 danger */
    public static void button(Ui ui, int x, int y, int w, int h, String label, int style, Runnable click) {
        Draw d = ui.d;
        boolean hover = ui.hover(x, y, w, h);
        float t = ui.anim(Map.entry("btn", x * 7919 + y), hover ? 1f : 0f, 20f);
        int base = style == 1 ? Theme.ACCENT : style == 2 ? 0xFF4A2630 : Theme.CARD_HOVER;
        int top = Colors.mix(base, 0xFFFFFFFF, t * 0.12f);
        if (style == 1) d.roundGradientH(x, y, w, h, 6, Colors.mix(Theme.ACCENT, 0xFFFFFFFF, t * 0.15f), Colors.mix(Theme.ACCENT2, 0xFFFFFFFF, t * 0.15f));
        else d.round(x, y, w, h, 6, top);
        int color = style == 2 ? Theme.DANGER : style == 1 ? 0xFFFFFFFF : Theme.TEXT;
        d.centered(d.fit(label, w - 8, true), x + w / 2, y + (h - 8) / 2, color, true);
        ui.hit(x, y, w, h, b -> { if (b != 0) return false; click.run(); return true; });
    }

    public static void slider(Ui ui, Setting.Number s, int x, int y, int w) {
        Draw d = ui.d;
        d.text(s.name(), x, y, Theme.TEXT);
        d.right(s.display(), x + w, y, Theme.DIM, false);
        int ty = y + 17;
        float f = ui.anim(s, (float) s.fraction(), 22f);
        d.round(x, ty, w, 4, 2, Theme.TRACK);
        int fill = Math.max(4, Math.round(f * w));
        d.roundGradientH(x, ty, fill, 4, 2, Theme.ACCENT, Theme.ACCENT2);
        int kx = x + Math.round(f * (w - 10));
        boolean hover = ui.hover(x, ty - 6, w, 16);
        d.circle(kx + 5, ty + 2, hover || ui.dragger != null ? 6 : 5, 0xFFFFFFFF);
        ui.hit(x - 2, ty - 6, w + 4, 16, b -> {
            if (b != 0) {
                if (b == 1) { s.reset(); return true; }
                return false;
            }
            ui.dragger = (px, py) -> s.setFraction((px - x - 5) / (double) (w - 10));
            ui.dragger.drag(ui.mx, ui.my);
            return true;
        });
    }

    public static void bool(Ui ui, Setting.Bool s, int x, int y, int w) {
        ui.d.text(s.name(), x, y + 3, Theme.TEXT);
        toggle(ui, s, x + w - 30, y, s.get(), s::toggle);
        ui.hit(x, y, w - 34, 18, b -> { if (b != 0) return false; s.toggle(); return true; });
    }

    /** @return height used */
    public static int mode(Ui ui, Setting.Mode s, int x, int y, int w) {
        Draw d = ui.d;
        d.text(s.name(), x, y + 4, Theme.TEXT);
        int bw = Math.min(w - 60, 120), bx = x + w - bw;
        boolean open = ui.isOpen(s);
        float t = ui.anim(Map.entry("open", s), open ? 1f : 0f, 18f);
        boolean hover = ui.hover(bx, y, bw, 20);
        d.round(bx, y, bw, 20, 6, hover ? Theme.CARD_HOVER : Theme.CARD_INNER);
        d.border(bx, y, bw, 20, 6, Theme.BORDER);
        d.text(d.fit(s.get(), bw - 24, false), bx + 8, y + 6, Theme.TEXT);
        d.right(open ? "▲" : "▼", bx + bw - 7, y + 6, Theme.DIM, false);
        ui.hit(bx, y, bw, 20, b -> { if (b != 0) return false; ui.toggleOpen(s); return true; });
        int extra = Math.round(t * s.options().size() * OPTION_H);
        if (extra > 1) {
            int oy = y + 22;
            ui.clip(bx, oy, bw, extra);
            for (int i = 0; i < s.options().size(); i++) {
                String option = s.options().get(i);
                int ry = oy + i * OPTION_H;
                boolean selected = option.equals(s.get());
                boolean over = ui.hover(bx, ry, bw, OPTION_H);
                if (over || selected) d.round(bx, ry, bw, OPTION_H - 1, 5, selected ? Colors.withAlpha(Theme.ACCENT, 60) : Theme.CARD_HOVER);
                d.text(option, bx + 8, ry + 5, selected ? Theme.ACCENT2 : Theme.TEXT);
                ui.hit(bx, ry, bw, OPTION_H, bt -> {
                    if (bt != 0) return false;
                    s.set(option);
                    ui.setOpen(s, false);
                    return true;
                });
            }
            ui.unclip();
        }
        return ROW_MODE + extra;
    }

    /** Hue, saturation, value and the colour they last produced (keeps the hue when saturation is 0). */
    private static final class Hsv {
        float h, s, v;
        int last;
        boolean init;
    }

    private static final Map<Setting<?>, Hsv> HSV = new HashMap<>();

    private static Hsv hsv(Setting.Color setting) {
        Hsv v = HSV.computeIfAbsent(setting, k -> new Hsv());
        if (!v.init || v.last != setting.get()) {
            float[] c = Colors.toHsv(setting.get());
            if (!v.init || (c[1] > 0.001f && c[2] > 0.001f)) v.h = c[0];
            v.s = c[1];
            v.v = c[2];
            v.last = setting.get();
            v.init = true;
        }
        return v;
    }

    private static void applyColor(Setting.Color setting, Hsv v, int alpha) {
        int c = Colors.fromHsv(v.h, v.s, v.v, alpha);
        v.last = c;
        setting.set(c);
    }

    public static int color(Ui ui, Setting.Color s, int x, int y, int w) {
        Draw d = ui.d;
        d.text(s.name(), x, y + 4, Theme.TEXT);
        int sw = 34, sx = x + w - sw;
        d.round(sx - 1, y - 1, sw + 2, 20, 6, Theme.BORDER);
        d.round(sx, y, sw, 18, 5, Theme.TRACK);
        d.round(sx, y, sw, 18, 5, s.get());
        d.right(String.format("#%06X", s.get() & 0xFFFFFF), sx - 8, y + 4, Theme.DIM, false);
        boolean open = ui.isOpen(s);
        ui.hit(x, y, w, 20, b -> { if (b != 0) return false; ui.toggleOpen(s); return true; });
        float t = ui.anim(Map.entry("open", s), open ? 1f : 0f, 18f);
        int extra = Math.round(t * PICKER_H);
        if (extra > 1) {
            int py = y + 26;
            ui.clip(x, py, w, extra);
            Hsv v = hsv(s);
            int pw = Math.min(w - 8, 150), sh = 60;
            // saturation / value square
            int cols = pw / 3;
            for (int i = 0; i < cols; i++) {
                int top = Colors.fromHsv(v.h, i / (float) (cols - 1), 1f, 255);
                ui.d.g.fillGradient(x + i * 3, py, x + i * 3 + 3, py + sh, top, 0xFF000000);
            }
            int knobX = x + Math.round(v.s * (cols * 3 - 1)), knobY = py + Math.round((1f - v.v) * (sh - 1));
            d.circle(knobX, knobY, 4, 0xFFFFFFFF);
            d.circle(knobX, knobY, 3, Colors.fromHsv(v.h, v.s, v.v, 255));
            final int fcols = cols;
            ui.hit(x, py, fcols * 3, sh, b -> {
                if (b != 0) return false;
                ui.dragger = (px, qy) -> {
                    v.s = (float) Math.max(0, Math.min(1, (px - x) / (fcols * 3 - 1)));
                    v.v = 1f - (float) Math.max(0, Math.min(1, (qy - py) / (sh - 1)));
                    applyColor(s, v, Colors.alpha(s.get()));
                };
                ui.dragger.drag(ui.mx, ui.my);
                return true;
            });
            // hue bar
            int hy = py + sh + 8;
            for (int i = 0; i < pw / 2; i++) d.rect(x + i * 2, hy, 2, 10, Colors.fromHsv(i / (float) (pw / 2), 1f, 1f, 255));
            int hx = x + Math.round(v.h * (pw - 4));
            d.round(hx - 1, hy - 2, 5, 14, 2, 0xFFFFFFFF);
            ui.hit(x, hy - 2, pw, 14, b -> {
                if (b != 0) return false;
                ui.dragger = (px, qy) -> {
                    v.h = (float) Math.max(0, Math.min(0.999, (px - x) / (pw - 4)));
                    applyColor(s, v, Colors.alpha(s.get()));
                };
                ui.dragger.drag(ui.mx, ui.my);
                return true;
            });
            // alpha bar
            int ay = hy + 18;
            int opaque = Colors.fromHsv(v.h, v.s, v.v, 255);
            for (int i = 0; i < pw / 3; i++) d.rect(x + i * 3, ay, 3, 10, Colors.mix(0xFF2A2D3D, opaque, i / (float) (pw / 3)));
            int ax = x + Math.round(Colors.alpha(s.get()) / 255f * (pw - 4));
            d.round(ax - 1, ay - 2, 5, 14, 2, 0xFFFFFFFF);
            ui.hit(x, ay - 2, pw, 14, b -> {
                if (b != 0) return false;
                ui.dragger = (px, qy) -> {
                    int a = (int) Math.round(Math.max(0, Math.min(1, (px - x) / (pw - 4))) * 255);
                    applyColor(s, v, a);
                };
                ui.dragger.drag(ui.mx, ui.my);
                return true;
            });
            ui.unclip();
        }
        return ROW_COLOR + extra;
    }

    public static void textBox(Ui ui, TextField f, int x, int y, int w, int h, String placeholder) {
        Draw d = ui.d;
        boolean focused = ui.focus == f;
        d.round(x, y, w, h, 6, Theme.CARD_INNER);
        d.border(x, y, w, h, 6, focused ? Theme.ACCENT : Theme.BORDER);
        String shown = f.text;
        int max = w - 16;
        while (shown.length() > 1 && d.width(shown) > max) shown = shown.substring(1);
        if (f.text.isEmpty() && !focused) d.text(placeholder, x + 8, y + (h - 8) / 2, Theme.FAINT);
        else d.text(shown, x + 8, y + (h - 8) / 2, Theme.TEXT);
        if (focused && (System.currentTimeMillis() / 500) % 2 == 0) d.rect(x + 9 + d.width(shown), y + 4, 1, h - 8, Theme.TEXT);
        ui.hit(x, y, w, h, b -> { if (b != 0) return false; ui.focus = f; return true; });
    }

    public static int text(Ui ui, Setting.Text s, int x, int y, int w) {
        ui.d.text(s.name(), x, y, Theme.TEXT);
        TextField f = ui.field(s, s.get(), s.maxLength());
        if (ui.focus != f && !f.text.equals(s.get())) f.set(s.get());
        f.onChange = () -> s.set(f.text);
        textBox(ui, f, x, y + 12, w, 18, "");
        return ROW_TEXT + 4;
    }

    public static String keyName(int key) {
        if (key < 0) return "None";
        try {
            return InputConstants.Type.KEYSYM.getOrCreate(key).getDisplayName().getString();
        } catch (RuntimeException e) {
            return "Key " + key;
        }
    }

    /** Draws one setting and returns the height it used. */
    public static int setting(Ui ui, Setting<?> s, int x, int y, int w) {
        if (s instanceof Setting.Bool b) { bool(ui, b, x, y, w); return ROW_BOOL; }
        if (s instanceof Setting.Number n) { slider(ui, n, x, y, w); return ROW_NUMBER; }
        if (s instanceof Setting.Mode m) return mode(ui, m, x, y, w);
        if (s instanceof Setting.Color c) return color(ui, c, x, y, w);
        if (s instanceof Setting.Text t) return text(ui, t, x, y, w);
        return 0;
    }

    /** Current height of a setting row without drawing it (used for layout). */
    public static int settingHeight(Ui ui, Setting<?> s) {
        if (s instanceof Setting.Bool) return ROW_BOOL;
        if (s instanceof Setting.Number) return ROW_NUMBER;
        if (s instanceof Setting.Mode m) return ROW_MODE + Math.round(ui.anim(Map.entry("open", s), ui.isOpen(s) ? 1f : 0f, 18f) * m.options().size() * OPTION_H);
        if (s instanceof Setting.Color) return ROW_COLOR + Math.round(ui.anim(Map.entry("open", s), ui.isOpen(s) ? 1f : 0f, 18f) * PICKER_H);
        if (s instanceof Setting.Text) return ROW_TEXT + 4;
        return 0;
    }
}
