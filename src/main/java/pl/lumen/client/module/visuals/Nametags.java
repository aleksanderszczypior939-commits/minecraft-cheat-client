package pl.lumen.client.module.visuals;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import pl.lumen.client.Lumen;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.gfx.Theme;
import pl.lumen.client.util.*;

public final class Nametags extends Module {
    private static volatile Nametags instance;
    private final Setting.Bool mobs = add(new Setting.Bool("Mobs", "Also tag mobs that have a name", false));
    private final Setting.Bool health = add(new Setting.Bool("Health", "Show health", true));
    private final Setting.Bool distance = add(new Setting.Bool("Distance", "Show distance", true));
    private final Setting.Number scale = add(new Setting.Number("Scale", "Text size", 0.4, 0.2, 1.0, 0.05));
    private final Setting.Number range = add(new Setting.Number("Range", "Maximum distance", 96, 8, 256, 4));
    private final Setting.Bool walls = add(new Setting.Bool("Through walls", "", true));

    public Nametags() {
        super("nametags", "Nametags", "Replaces player name tags with readable ones showing health and distance.", Category.VISUALS, false);
    }

    /** True while this module draws the tag of the given entity itself. */
    public static boolean replaces(Entity e) { return instance != null && e instanceof Player; }

    @Override protected void onEnable() {
        instance = this;
        listen(Events.Render3D.class, e -> render(e.partialTick()));
    }

    @Override protected void onDisable() { if (instance == this) instance = null; }

    private void render(float partial) {
        var level = Mc.level();
        var me = Mc.player();
        if (level == null || me == null) return;
        for (Entity en : level.entitiesForRendering()) {
            if (en == me || en.isRemoved() || !(en instanceof LivingEntity le) || me.distanceTo(en) > range.get()) continue;
            boolean isPlayer = en instanceof Player;
            if (!isPlayer && !(mobs.get() && en.hasCustomName())) continue;
            if (isPlayer && ((Player) en).isSpectator()) continue;
            StringBuilder sb = new StringBuilder(en.getName().getString());
            if (health.get()) sb.append("  ").append(String.format("%.0f", le.getHealth() + le.getAbsorptionAmount())).append("\u2665");
            if (distance.get()) sb.append("  ").append(String.format("%.0fm", me.distanceTo(en)));
            int c = isPlayer && Lumen.friends().contains(((Player) en).getGameProfile().name()) ? Theme.OK : 0xFFFFFFFF;
            Vec3 at = en.getPosition(partial).add(0, en.getBbHeight() + 0.45, 0);
            Gizmo3d.text(sb.toString(), at, c, scale.asFloat(), walls.get());
        }
    }
}
