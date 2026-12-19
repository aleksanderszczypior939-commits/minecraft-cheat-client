package pl.lumen.client.module.visuals;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import pl.lumen.client.Lumen;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.gfx.Theme;
import pl.lumen.client.util.*;

/** Glowing outlines that show through walls, using the game's own outline renderer. */
public final class Chams extends Module {
    private static volatile Chams instance;
    private final Setting.Bool players = add(new Setting.Bool("Players", "", true));
    private final Setting.Bool hostile = add(new Setting.Bool("Hostile", "", true));
    private final Setting.Bool passive = add(new Setting.Bool("Passive", "", false));
    private final Setting.Number range = add(new Setting.Number("Range", "Maximum distance", 64, 8, 256, 4));
    private final Setting.Color color = add(new Setting.Color("Player colour", "", 0xFF7C5CFF));

    public Chams() {
        super("chams", "Chams", "Colours entities with an outline you can see through walls.", Category.VISUALS, true);
    }

    @Override protected void onEnable() { instance = this; }
    @Override protected void onDisable() { if (instance == this) instance = null; }

    /** RGB colour of the outline for this entity, or null when it gets none. */
    public static Integer colorFor(Entity e) {
        Chams c = instance;
        var me = Mc.player();
        if (c == null || me == null || e == me || !(e instanceof LivingEntity) || e instanceof ArmorStand) return null;
        if (me.distanceTo(e) > c.range.get()) return null;
        if (e instanceof Player p) {
            if (!c.players.get()) return null;
            return (Lumen.friends().contains(p.getGameProfile().name()) ? Theme.OK : c.color.get()) & 0xFFFFFF;
        }
        if (e instanceof Enemy) return c.hostile.get() ? Theme.DANGER & 0xFFFFFF : null;
        return c.passive.get() ? Theme.ACCENT2 & 0xFFFFFF : null;
    }
}
