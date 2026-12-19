package pl.lumen.client.module.visuals;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.gfx.Theme;

public final class PlayerEsp extends EspBase {
    private final Setting.Bool healthColor = add(new Setting.Bool("Health colour", "Colour boxes from green to red by health", false));
    private final Setting.Bool invisible = add(new Setting.Bool("Invisible", "Also show invisible players", true));

    public PlayerEsp() { super("playeresp", "Player ESP", "Draws boxes around other players."); }

    @Override protected boolean accept(Entity e) {
        return e instanceof Player p && !p.isSpectator() && (invisible.get() || !p.isInvisible());
    }

    @Override protected int colorOf(Entity e) {
        if (healthColor.get() && e instanceof Player p && !pl.lumen.client.Lumen.friends().contains(p.getGameProfile().name())) {
            return Colors.mix(Theme.DANGER, Theme.OK, Math.max(0f, Math.min(1f, p.getHealth() / Math.max(1f, p.getMaxHealth()))));
        }
        return super.colorOf(e);
    }
}
