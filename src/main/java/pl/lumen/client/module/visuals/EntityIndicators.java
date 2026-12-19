package pl.lumen.client.module.visuals;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import pl.lumen.client.Lumen;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.gfx.Draw;
import pl.lumen.client.gfx.Theme;
import pl.lumen.client.hud.Overlay;
import pl.lumen.client.util.*;

/** Dots on a ring around the crosshair that point towards nearby entities. */
public final class EntityIndicators extends Module implements Overlay {
    private final Setting.Bool players = add(new Setting.Bool("Players", "", true));
    private final Setting.Bool hostile = add(new Setting.Bool("Hostile", "", true));
    private final Setting.Bool passive = add(new Setting.Bool("Passive", "", false));
    private final Setting.Number range = add(new Setting.Number("Range", "Maximum distance", 40, 8, 128, 2));
    private final Setting.Number radius = add(new Setting.Number("Ring radius", "Pixels from the crosshair", 70, 30, 160, 5));

    public EntityIndicators() {
        super("indicators", "Entity Indicators", "Shows the direction of nearby entities around your crosshair.", Category.VISUALS, true);
    }

    @Override
    public void drawOverlay(Draw d, int w, int h, float partial) {
        var level = Mc.level();
        var me = Mc.player();
        if (level == null || me == null) return;
        int cx = w / 2, cy = h / 2, r = radius.asInt();
        float yaw = me.getViewYRot(partial);
        for (Entity e : level.entitiesForRendering()) {
            if (e == me || !(e instanceof LivingEntity) || e instanceof ArmorStand || e.isRemoved()) continue;
            boolean show = e instanceof Player ? players.get() : e instanceof Enemy ? hostile.get() : passive.get();
            double dist = me.distanceTo(e);
            if (!show || dist > range.get()) continue;
            double dx = e.getX() - me.getX(), dz = e.getZ() - me.getZ();
            float rel = MathUtil.wrapDegrees((float) Math.toDegrees(Math.atan2(-dx, dz)) - yaw);
            double a = Math.toRadians(rel);
            int c = e instanceof Player p && Lumen.friends().contains(p.getGameProfile().name()) ? Theme.OK : e instanceof Enemy ? Theme.DANGER : e instanceof Player ? 0xFFFFFFFF : Theme.ACCENT2;
            float fade = (float) (1.0 - 0.6 * dist / range.get());
            for (int i = 0; i < 4; i++) {
                int px = cx + (int) Math.round(Math.sin(a) * (r + i * 3));
                int py = cy - (int) Math.round(Math.cos(a) * (r + i * 3));
                d.circle(px, py, i == 0 ? 3 : 2, Colors.fade(c, fade * (1f - i * 0.2f)));
            }
        }
    }
}
