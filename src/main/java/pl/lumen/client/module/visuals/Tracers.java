package pl.lumen.client.module.visuals;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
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

public final class Tracers extends Module {
    private final Setting.Bool players = add(new Setting.Bool("Players", "", true));
    private final Setting.Bool hostile = add(new Setting.Bool("Hostile", "", false));
    private final Setting.Bool passive = add(new Setting.Bool("Passive", "", false));
    private final Setting.Bool items = add(new Setting.Bool("Items", "", false));
    private final Setting.Number range = add(new Setting.Number("Range", "Maximum distance", 96, 8, 256, 4));
    private final Setting.Number width = add(new Setting.Number("Line width", "", 2.0, 1.0, 5.0, 0.5));
    private final Setting.Color color = add(new Setting.Color("Color", "Player line colour", 0xFFFFFFFF));

    public Tracers() {
        super("tracers", "Tracers", "Draws lines from your crosshair to entities.", Category.VISUALS, true);
    }

    @Override protected void onEnable() { listen(Events.Render3D.class, e -> render(e.partialTick())); }

    private void render(float partial) {
        var level = Mc.level();
        var me = Mc.player();
        if (level == null || me == null) return;
        Vec3 start = me.getEyePosition(partial).add(me.getViewVector(partial).scale(0.6)).add(0, -0.12, 0);
        for (Entity en : level.entitiesForRendering()) {
            if (en == me || en.isRemoved() || me.distanceTo(en) > range.get()) continue;
            int c;
            if (en instanceof Player p) {
                if (!players.get()) continue;
                c = Lumen.friends().contains(p.getGameProfile().name()) ? Theme.OK : color.get();
            } else if (en instanceof ItemEntity) {
                if (!items.get()) continue;
                c = Theme.WARN;
            } else if (en instanceof LivingEntity && !(en instanceof ArmorStand)) {
                if (en instanceof Enemy ? !hostile.get() : !passive.get()) continue;
                c = en instanceof Enemy ? Theme.DANGER : Theme.ACCENT2;
            } else continue;
            Vec3 end = en.getPosition(partial).add(0, en.getBbHeight() / 2, 0);
            Gizmo3d.line(start, end, c, width.asFloat(), true);
        }
    }
}
