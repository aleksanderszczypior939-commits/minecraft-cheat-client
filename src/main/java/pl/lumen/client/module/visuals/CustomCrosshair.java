package pl.lumen.client.module.visuals;

import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.gfx.Draw;
import pl.lumen.client.hud.Overlay;
import pl.lumen.client.util.*;

public final class CustomCrosshair extends Module implements Overlay {
    private static volatile CustomCrosshair instance;
    private final Setting.Mode style = add(new Setting.Mode("Style", "Shape of the crosshair", "Cross", "Cross", "Dot", "Circle", "T-shape"));
    private final Setting.Number size = add(new Setting.Number("Size", "Length of each arm", 6, 1, 20, 1));
    private final Setting.Number thickness = add(new Setting.Number("Thickness", "", 2, 1, 5, 1));
    private final Setting.Number gap = add(new Setting.Number("Gap", "Space in the middle", 3, 0, 12, 1));
    private final Setting.Bool outline = add(new Setting.Bool("Outline", "Dark outline for contrast", true));
    private final Setting.Bool dynamic = add(new Setting.Bool("Dynamic", "Widen while moving", true));
    private final Setting.Color color = add(new Setting.Color("Color", "", 0xFFFFFFFF));
    private final Setting.Color targetColor = add(new Setting.Color("Target colour", "Colour while aiming at an entity", 0xFFF87171));
    private float spread;

    public CustomCrosshair() {
        super("crosshair", "Custom Crosshair", "Replaces the vanilla crosshair with your own design.", Category.VISUALS, false);
        gap.visibleWhen(() -> style.is("Cross") || style.is("T-shape"));
        size.visibleWhen(() -> !style.is("Dot"));
    }

    public static boolean replacesVanilla() {
        CustomCrosshair c = instance;
        return c != null && Mc.mc().options.getCameraType().isFirstPerson();
    }

    @Override protected void onEnable() { instance = this; }
    @Override protected void onDisable() { if (instance == this) instance = null; }

    @Override
    public void drawOverlay(Draw d, int w, int h, float partial) {
        var mc = Mc.mc();
        if (!mc.options.getCameraType().isFirstPerson() || mc.screen != null) return;
        int cx = w / 2, cy = h / 2, t = thickness.asInt(), len = size.asInt();
        float target = dynamic.get() && Moves.moving() ? 4f : 0f;
        spread += (target - spread) * 0.2f;
        int g = gap.asInt() + Math.round(spread);
        int c = mc.crosshairPickEntity != null ? targetColor.get() : color.get();
        int half = t / 2;
        if (style.is("Dot")) {
            int s = Math.max(2, t + 1);
            if (outline.get()) d.rect(cx - s / 2 - 1, cy - s / 2 - 1, s + 2, s + 2, 0xCC000000);
            d.rect(cx - s / 2, cy - s / 2, s, s, c);
        } else if (style.is("Circle")) {
            int r = len;
            for (int deg = 0; deg < 360; deg += 6) {
                double a = Math.toRadians(deg);
                int px = cx + (int) Math.round(Math.cos(a) * r), py = cy + (int) Math.round(Math.sin(a) * r);
                if (outline.get()) d.rect(px - t / 2 - 1, py - t / 2 - 1, t + 2, t + 2, 0xCC000000);
            }
            for (int deg = 0; deg < 360; deg += 6) {
                double a = Math.toRadians(deg);
                int px = cx + (int) Math.round(Math.cos(a) * r), py = cy + (int) Math.round(Math.sin(a) * r);
                d.rect(px - t / 2, py - t / 2, t, t, c);
            }
        } else {
            boolean top = !style.is("T-shape");
            int[][] arms = {
                    {cx - half, cy + g, t, len}, {cx - len - g, cy - half, len, t}, {cx + g + 1, cy - half, len, t}, {cx - half, cy - g - len, t, len}};
            for (int i = 0; i < 4; i++) {
                if (i == 3 && !top) continue;
                int[] a = arms[i];
                if (outline.get()) d.rect(a[0] - 1, a[1] - 1, a[2] + 2, a[3] + 2, 0xCC000000);
            }
            for (int i = 0; i < 4; i++) {
                if (i == 3 && !top) continue;
                int[] a = arms[i];
                d.rect(a[0], a[1], a[2], a[3], c);
            }
        }
    }
}
