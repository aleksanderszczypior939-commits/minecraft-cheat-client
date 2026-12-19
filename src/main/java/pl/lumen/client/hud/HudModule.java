package pl.lumen.client.hud;

import pl.lumen.client.core.Category;
import pl.lumen.client.core.Module;
import pl.lumen.client.core.Setting;
import pl.lumen.client.gfx.Draw;
import pl.lumen.client.gfx.Theme;

/**
 * A module that shows an element on the screen. Position is stored as a fraction of the free
 * space, so it survives window and GUI scale changes. The HUD editor moves it.
 */
public abstract class HudModule extends Module {
    public final Setting.Number posX, posY, scale, opacity;
    public final Setting.Color color;
    public final Setting.Bool background;
    private final double defaultX, defaultY;

    protected HudModule(String id, String name, String description, double defX, double defY) {
        super(id, name, description, Category.VISUALS, false);
        defaultX = defX;
        defaultY = defY;
        posX = add(new Setting.Number("Position X", "", defX, 0, 1, 0.0005)).visibleWhen(() -> false);
        posY = add(new Setting.Number("Position Y", "", defY, 0, 1, 0.0005)).visibleWhen(() -> false);
        scale = add(new Setting.Number("Scale", "Size of the element", 1.0, 0.5, 2.5, 0.05));
        opacity = add(new Setting.Number("Opacity", "How opaque the element is", 1.0, 0.1, 1.0, 0.05));
        background = add(new Setting.Bool("Background", "Draw a panel behind the element", true));
        color = add(new Setting.Color("Accent", "Accent colour of the element", Theme.ACCENT2));
    }

    public double defaultX() { return defaultX; }
    public double defaultY() { return defaultY; }

    /** Size of the element at scale 1. {@code preview} is true in the editor, where no real data may exist. */
    public abstract int width(Draw d, boolean preview);
    public abstract int height(Draw d, boolean preview);
    public abstract void draw(Draw d, boolean preview, float partialTick);

    protected void panel(Draw d, int w, int h) {
        if (background.get()) {
            d.round(0, 0, w, h, 6, 0xB0101118);
            d.border(0, 0, w, h, 6, 0x40FFFFFF);
        }
    }

    protected int accent() { return color.get(); }
}
