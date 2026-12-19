package pl.lumen.client.module.visuals;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import pl.lumen.client.Lumen;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.gfx.Theme;
import pl.lumen.client.util.*;

/** Common machinery of the box-style ESP modules. */
abstract class EspBase extends Module {
    protected final Setting.Mode style = add(new Setting.Mode("Style", "Outline, filled or both", "Outline", "Outline", "Filled", "Both"));
    protected final Setting.Number width = add(new Setting.Number("Line width", "", 2.0, 1.0, 5.0, 0.5));
    protected final Setting.Number range = add(new Setting.Number("Range", "Maximum distance in blocks", 64, 8, 256, 4));
    protected final Setting.Bool walls = add(new Setting.Bool("Through walls", "Draw on top of terrain", true));
    protected final Setting.Color color = add(new Setting.Color("Color", "", 0xFF7C5CFF));

    protected EspBase(String id, String name, String description) {
        super(id, name, description, Category.VISUALS, true);
    }

    protected abstract boolean accept(Entity e);

    protected int colorOf(Entity e) {
        if (e instanceof Player p && Lumen.friends().contains(p.getGameProfile().name())) return Theme.OK;
        if (e instanceof Enemy) return Theme.DANGER;
        return color.get();
    }

    @Override protected void onEnable() { listen(Events.Render3D.class, e -> render(e.partialTick())); }

    private void render(float partial) {
        var level = Mc.level();
        var me = Mc.player();
        if (level == null || me == null) return;
        for (Entity e : level.entitiesForRendering()) {
            if (e == me || e.isRemoved() || me.distanceTo(e) > range.get() || !accept(e)) continue;
            int c = colorOf(e);
            int fill = style.is("Outline") ? 0 : Colors.withAlpha(c, 0x38);
            if (style.is("Filled")) Gizmo3d.box(Gizmo3d.box(e, partial), Colors.withAlpha(c, 0), 1f, fill, walls.get());
            else Gizmo3d.box(Gizmo3d.box(e, partial), c, width.asFloat(), fill, walls.get());
        }
    }
}
