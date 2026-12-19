package pl.lumen.client.gui;

import java.util.*;
import pl.lumen.client.gfx.Anim;
import pl.lumen.client.gfx.Draw;

/**
 * Immediate-mode UI context shared by the ClickGUI and the HUD editor. Widgets are drawn every
 * frame and register the rectangles that react to the mouse; the next click is matched
 * against the rectangles of the last frame.
 */
public final class Ui {
    public interface Click { boolean on(int button); }
    public interface Dragger { void drag(double x, double y); }
    private record Hit(int x, int y, int w, int h, Click click) {}

    public Draw d;
    public int mx, my;
    public float dt;
    public long frame;
    public Dragger dragger;
    public TextField focus;

    private final List<Hit> hits = new ArrayList<>();
    private final Map<Object, Anim> anims = new HashMap<>();
    private final Set<Object> open = new HashSet<>();
    private final Map<Object, TextField> fields = new HashMap<>();
    private boolean clipOn;
    private int cx0, cy0, cx1, cy1;

    public void begin(Draw draw, int mouseX, int mouseY, float seconds) {
        d = draw;
        mx = mouseX;
        my = mouseY;
        dt = seconds;
        frame++;
        hits.clear();
        clipOn = false;
    }

    // ---- clipping (also limits where clicks are accepted)

    public void clip(int x, int y, int w, int h) {
        clipOn = true;
        cx0 = x; cy0 = y; cx1 = x + w; cy1 = y + h;
        d.clip(x, y, w, h);
    }

    public void unclip() {
        clipOn = false;
        d.unclip();
    }

    public boolean visible(int x, int y, int w, int h) {
        return !clipOn || (x < cx1 && x + w > cx0 && y < cy1 && y + h > cy0);
    }

    // ---- hits

    public void hit(int x, int y, int w, int h, Click click) {
        if (clipOn) {
            int x0 = Math.max(x, cx0), y0 = Math.max(y, cy0), x1 = Math.min(x + w, cx1), y1 = Math.min(y + h, cy1);
            if (x1 <= x0 || y1 <= y0) return;
            x = x0; y = y0; w = x1 - x0; h = y1 - y0;
        }
        hits.add(new Hit(x, y, w, h, click));
    }

    public boolean hover(int x, int y, int w, int h) {
        if (clipOn && (my < cy0 || my >= cy1 || mx < cx0 || mx >= cx1)) return false;
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    public boolean click(double x, double y, int button) {
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (x >= h.x && x < h.x + h.w && y >= h.y && y < h.y + h.h && h.click.on(button)) return true;
        }
        return false;
    }

    // ---- animation and state

    public float anim(Object key, float target) { return anim(key, target, 16f); }

    public float anim(Object key, float target, float speed) {
        Anim a = anims.computeIfAbsent(key, k -> {
            Anim n = new Anim(target);
            return n;
        });
        a.to(target);
        return a.update(dt, speed);
    }

    public boolean isOpen(Object key) { return open.contains(key); }

    public void toggleOpen(Object key) {
        if (!open.remove(key)) open.add(key);
    }

    public void setOpen(Object key, boolean value) {
        if (value) open.add(key);
        else open.remove(key);
    }

    public TextField field(Object key, String initial, int maxLength) {
        return fields.computeIfAbsent(key, k -> new TextField(initial, maxLength));
    }

    public void stopEditing() { focus = null; }
}
