package pl.lumen.client.module.visuals;

import net.minecraft.core.Direction;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.gfx.Draw;
import pl.lumen.client.gfx.Theme;
import pl.lumen.client.hud.HudModule;
import pl.lumen.client.util.Mc;

public final class CoordinatesHud extends HudModule {
    private final Setting.Number decimals = add(new Setting.Number("Decimals", "Digits after the comma", 1, 0, 3, 1));
    private final Setting.Bool facing = add(new Setting.Bool("Facing", "Show the compass direction", true));
    private final Setting.Bool nether = add(new Setting.Bool("Other dimension", "Show Nether or Overworld equivalent", true));

    public CoordinatesHud() {
        super("coordshud", "Coordinates HUD", "Shows your position and direction.", 0.01, 0.01);
    }

    private String[] lines(boolean preview) {
        var p = Mc.player();
        double x = preview || p == null ? 128.5 : p.getX(), y = preview || p == null ? 64 : p.getY(), z = preview || p == null ? -342.25 : p.getZ();
        String fmt = "%." + decimals.asInt() + "f";
        String main = String.format("XYZ  " + fmt + "  " + fmt + "  " + fmt, x, y, z);
        java.util.List<String> out = new java.util.ArrayList<>();
        out.add(main);
        if (nether.get()) {
            boolean inNether = !preview && Mc.level() != null && Mc.level().dimension().identifier().getPath().equals("the_nether");
            double f = inNether ? 8.0 : 1.0 / 8.0;
            if (preview || Mc.level() == null || inNether || Mc.level().dimension().identifier().getPath().equals("overworld"))
                out.add(String.format((inNether ? "Overworld" : "Nether") + "  " + fmt + "  " + fmt, x * f, z * f));
        }
        if (facing.get()) {
            Direction dir = preview || p == null ? Direction.SOUTH : p.getDirection();
            out.add("Facing  " + dir.getName().substring(0, 1).toUpperCase() + dir.getName().substring(1));
        }
        return out.toArray(new String[0]);
    }

    @Override public int width(Draw d, boolean preview) {
        int w = 60;
        for (String l : lines(preview)) w = Math.max(w, d.width(l, false) + 16);
        return w;
    }

    @Override public int height(Draw d, boolean preview) { return lines(preview).length * 12 + 8; }

    @Override
    public void draw(Draw d, boolean preview, float partial) {
        panel(d, width(d, preview), height(d, preview));
        int y = 5;
        String[] lines = lines(preview);
        for (int i = 0; i < lines.length; i++) {
            d.text(lines[i], 8, y, i == 0 ? Theme.TEXT : Theme.DIM, i == 0);
            y += 12;
        }
    }
}
