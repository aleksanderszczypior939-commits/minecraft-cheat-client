package pl.lumen.client.module.combat;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import pl.lumen.client.Lumen;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.gfx.Theme;
import pl.lumen.client.util.*;

public final class HitboxVisualizer extends Module {
    private final Setting.Bool players = add(new Setting.Bool("Players", "", true));
    private final Setting.Bool mobs = add(new Setting.Bool("Mobs", "", true));
    private final Setting.Bool items = add(new Setting.Bool("Items", "", false));
    private final Setting.Bool lookLine = add(new Setting.Bool("View line", "Draw where each entity looks", true));
    private final Setting.Number range = add(new Setting.Number("Range", "Maximum distance", 32, 4, 96, 1));
    private final Setting.Number width = add(new Setting.Number("Line width", "", 2.0, 1.0, 5.0, 0.5));
    private final Setting.Color color = add(new Setting.Color("Color", "", 0xFFFFFFFF));

    public HitboxVisualizer() {
        super("hitbox", "Hitbox Visualizer", "Shows the hitboxes the game uses for hits.", Category.COMBAT, false);
    }

    @Override protected void onEnable() { listen(Events.Render3D.class, e -> render(e.partialTick())); }

    private void render(float partial) {
        var level = Mc.level();
        var me = Mc.player();
        if (level == null || me == null) return;
        for (Entity e : level.entitiesForRendering()) {
            if (e == me || me.distanceTo(e) > range.get()) continue;
            boolean show = e instanceof Player ? players.get() : e instanceof ItemEntity ? items.get() : e instanceof LivingEntity && mobs.get();
            if (!show) continue;
            int c = e instanceof Player p && Lumen.friends().contains(p.getGameProfile().name()) ? Theme.OK : e instanceof Enemy ? Theme.DANGER : color.get();
            Gizmo3d.box(Gizmo3d.box(e, partial), c, width.asFloat(), 0, false);
            if (lookLine.get() && e instanceof LivingEntity le) {
                Vec3 eye = le.getEyePosition(partial);
                Gizmo3d.line(eye, eye.add(le.getViewVector(partial).scale(2.0)), 0xFF3B82F6, width.asFloat(), false);
            }
        }
    }
}
