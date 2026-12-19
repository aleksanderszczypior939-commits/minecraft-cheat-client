package pl.lumen.client.gfx;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import pl.lumen.client.core.Colors;

/**
 * Drawing helpers on top of GuiGraphics: rounded rectangles with smooth corners, gradients,
 * soft shadows and text. Every colour is multiplied by {@link #alpha}, which is how whole
 * screens fade in and out.
 */
public final class Draw {
    public final GuiGraphics g;
    public final Font font;
    public float alpha = 1f;

    public Draw(GuiGraphics g) {
        this.g = g;
        this.font = Minecraft.getInstance().font;
    }

    private int a(int color) { return alpha >= 1f ? color : Colors.fade(color, alpha); }

    public void rect(int x, int y, int w, int h, int color) {
        if (w <= 0 || h <= 0) return;
        color = a(color);
        if (Colors.alpha(color) == 0) return;
        g.fill(x, y, x + w, y + h, color);
    }

    /** Horizontal inset (in pixels, fractional) of a rounded corner at the given row. */
    private static float inset(int row, int r) {
        float dy = r - row - 0.5f;
        return r - (float) Math.sqrt(Math.max(0, r * (float) r - dy * dy));
    }

    public void round(int x, int y, int w, int h, int r, int color) {
        if (w <= 0 || h <= 0) return;
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        color = a(color);
        if (Colors.alpha(color) == 0) return;
        if (r == 0) { g.fill(x, y, x + w, y + h, color); return; }
        g.fill(x, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            float e = inset(i, r);
            int x0 = (int) Math.floor(e);
            float frac = e - x0;
            int edge = Colors.fade(color, 1f - frac);
            int top = y + i, bottom = y + h - 1 - i;
            g.fill(x + x0 + 1, top, x + w - x0 - 1, top + 1, color);
            g.fill(x + x0 + 1, bottom, x + w - x0 - 1, bottom + 1, color);
            if (Colors.alpha(edge) > 0) {
                g.fill(x + x0, top, x + x0 + 1, top + 1, edge);
                g.fill(x + w - x0 - 1, top, x + w - x0, top + 1, edge);
                g.fill(x + x0, bottom, x + x0 + 1, bottom + 1, edge);
                g.fill(x + w - x0 - 1, bottom, x + w - x0, bottom + 1, edge);
            }
        }
    }

    /** Vertical gradient inside a rounded rectangle. */
    public void roundGradient(int x, int y, int w, int h, int r, int top, int bottom) {
        if (w <= 0 || h <= 0) return;
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        int ct = a(top), cb = a(bottom);
        g.fillGradient(x, y + r, x + w, y + h - r, Colors.mix(ct, cb, (float) r / h), Colors.mix(ct, cb, 1f - (float) r / h));
        for (int i = 0; i < r; i++) {
            float e = r == 0 ? 0 : inset(i, r);
            int x0 = (int) Math.ceil(e);
            int rowTop = Colors.mix(ct, cb, (i + 0.5f) / h);
            int rowBottom = Colors.mix(ct, cb, (h - i - 0.5f) / h);
            g.fill(x + x0, y + i, x + w - x0, y + i + 1, rowTop);
            g.fill(x + x0, y + h - 1 - i, x + w - x0, y + h - i, rowBottom);
        }
    }

    /** Horizontal gradient inside a rounded rectangle (column by column, use on small shapes). */
    public void roundGradientH(int x, int y, int w, int h, int r, int left, int right) {
        if (w <= 0 || h <= 0) return;
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        int cl = a(left), cr = a(right);
        for (int i = 0; i < w; i++) {
            int dist = Math.min(i, w - 1 - i);
            int inset = dist < r ? (int) Math.ceil(inset(dist, r)) : 0;
            g.fill(x + i, y + inset, x + i + 1, y + h - inset, Colors.mix(cl, cr, (i + 0.5f) / w));
        }
    }

    /** One pixel outline following the rounded shape. */
    public void border(int x, int y, int w, int h, int r, int color) {
        if (w <= 2 || h <= 2) return;
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        color = a(color);
        if (Colors.alpha(color) == 0) return;
        for (int row = 0; row < h; row++) {
            int outer = row < r ? (int) Math.ceil(inset(row, r)) : row >= h - r ? (int) Math.ceil(inset(h - 1 - row, r)) : 0;
            if (row == 0 || row == h - 1) {
                g.fill(x + outer, y + row, x + w - outer, y + row + 1, color);
                continue;
            }
            int innerRow = row - 1, innerH = h - 2, ir = Math.max(0, r - 1);
            int inner = 1;
            if (ir > 0) {
                if (innerRow < ir) inner = 1 + (int) Math.ceil(inset(innerRow, ir));
                else if (innerRow >= innerH - ir) inner = 1 + (int) Math.ceil(inset(innerH - 1 - innerRow, ir));
            }
            inner = Math.max(inner, outer + 1);
            g.fill(x + outer, y + row, x + inner, y + row + 1, color);
            g.fill(x + w - inner, y + row, x + w - outer, y + row + 1, color);
        }
    }

    /** Soft drop shadow under a rounded rectangle. */
    public void shadow(int x, int y, int w, int h, int r, int spread, int color) {
        for (int k = spread; k >= 1; k--) {
            float t = 1f - (float) k / (spread + 1);
            int c = Colors.fade(color, t * t * 0.28f);
            round(x - k, y - k + spread / 3, w + 2 * k, h + 2 * k, r + k, c);
        }
    }

    public void circle(int cx, int cy, int radius, int color) {
        round(cx - radius, cy - radius, radius * 2, radius * 2, radius, color);
    }

    // ---- text

    public int width(String s, boolean bold) { return font.width(Txt.of(s, bold)); }
    public int width(String s) { return width(s, false); }
    public int lineHeight() { return font.lineHeight; }

    public void text(String s, int x, int y, int color, boolean bold) {
        color = a(color);
        if (Colors.alpha(color) < 6 || s.isEmpty()) return;
        g.drawString(font, Txt.of(s, bold), x, y, color, false);
    }

    public void text(String s, int x, int y, int color) { text(s, x, y, color, false); }

    public void textShadow(String s, int x, int y, int color, boolean bold) {
        color = a(color);
        if (Colors.alpha(color) < 6 || s.isEmpty()) return;
        g.drawString(font, Txt.of(s, bold), x, y, color, true);
    }

    public void centered(String s, int cx, int y, int color, boolean bold) {
        text(s, cx - width(s, bold) / 2, y, color, bold);
    }

    public void right(String s, int rx, int y, int color, boolean bold) {
        text(s, rx - width(s, bold), y, color, bold);
    }

    /** Text cut with an ellipsis so that it fits into maxWidth. */
    public String fit(String s, int maxWidth, boolean bold) {
        if (width(s, bold) <= maxWidth) return s;
        String cut = s;
        while (cut.length() > 1 && width(cut + "…", bold) > maxWidth) cut = cut.substring(0, cut.length() - 1);
        return cut + "…";
    }

    public void clip(int x, int y, int w, int h) { g.enableScissor(x, y, x + w, y + h); }
    public void unclip() { g.disableScissor(); }
}
