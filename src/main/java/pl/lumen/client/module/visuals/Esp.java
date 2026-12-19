package pl.lumen.client.module.visuals;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;

public final class Esp extends EspBase {
    private final Setting.Bool players = add(new Setting.Bool("Players", "", true));
    private final Setting.Bool mobs = add(new Setting.Bool("Mobs", "", true));
    private final Setting.Bool items = add(new Setting.Bool("Items", "", false));

    public Esp() { super("esp", "ESP", "Draws boxes around players, mobs and items."); }

    @Override protected boolean accept(Entity e) {
        if (e instanceof Player) return players.get();
        if (e instanceof ItemEntity) return items.get();
        return e instanceof LivingEntity && !(e instanceof ArmorStand) && mobs.get();
    }
}
