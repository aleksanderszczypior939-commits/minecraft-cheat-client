package pl.lumen.client.module.visuals;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;

public final class EntityEsp extends EspBase {
    private final Setting.Bool hostile = add(new Setting.Bool("Hostile", "Monsters (red)", true));
    private final Setting.Bool passive = add(new Setting.Bool("Passive", "Animals and villagers", true));

    public EntityEsp() { super("entityesp", "Entity ESP", "Draws boxes around mobs and animals."); }

    @Override protected boolean accept(Entity e) {
        if (!(e instanceof LivingEntity) || e instanceof Player || e instanceof ArmorStand) return false;
        return e instanceof Enemy ? hostile.get() : passive.get();
    }
}
