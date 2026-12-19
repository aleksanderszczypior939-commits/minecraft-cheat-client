package pl.lumen.client.module.movement;

import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;
import pl.lumen.client.Lumen;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.util.*;

public final class ElytraHelper extends Module {
    private final Setting.Bool takeoff = add(new Setting.Bool("Auto takeoff", "Open the elytra by itself while falling", true));
    private final Setting.Bool firework = add(new Setting.Bool("Auto firework", "Use a firework rocket when you get slow", false));
    private final Setting.Number minSpeed = add(new Setting.Number("Min speed", "Blocks per second below which a rocket is used", 14, 5, 40, 1));
    private final Setting.Bool warn = add(new Setting.Bool("Durability warning", "Warn when the elytra is about to break", true));
    private int rocketCooldown;
    private boolean warned;

    public ElytraHelper() {
        super("elytra", "Elytra Helper", "Opens the elytra, keeps speed with rockets and warns about durability.", Category.MOVEMENT, false);
        minSpeed.visibleWhen(firework::get);
    }

    @Override protected void onEnable() { listen(Events.Tick.class, e -> tick()); }

    private void tick() {
        var mc = Mc.mc();
        var p = mc.player;
        if (p == null || mc.gameMode == null || mc.getConnection() == null) return;
        var chest = p.getItemBySlot(EquipmentSlot.CHEST);
        if (!chest.is(Items.ELYTRA)) { warned = false; return; }
        if (warn.get() && chest.getMaxDamage() - chest.getDamageValue() <= 12 && !warned) {
            warned = true;
            Lumen.notifications().push("Elytra", "Almost broken", Notifications.Kind.WARNING, Lumen.now(), 4000);
        }
        if (chest.getMaxDamage() - chest.getDamageValue() > 12) warned = false;
        if (takeoff.get() && !p.onGround() && !p.isFallFlying() && !p.isInWater() && !p.getAbilities().flying
                && p.getDeltaMovement().y < -0.1 && p.fallDistance > 0.6 && chest.getDamageValue() < chest.getMaxDamage() - 1) {
            if (p.tryToStartFallFlying()) {
                mc.getConnection().send(new ServerboundPlayerCommandPacket(p, ServerboundPlayerCommandPacket.Action.START_FALL_FLYING));
            }
        }
        if (rocketCooldown > 0) rocketCooldown--;
        if (firework.get() && p.isFallFlying() && rocketCooldown == 0) {
            double bps = p.getDeltaMovement().length() * 20;
            if (bps < minSpeed.get()) useRocket();
        }
    }

    private void useRocket() {
        var mc = Mc.mc();
        var p = mc.player;
        if (p.getOffhandItem().is(Items.FIREWORK_ROCKET)) {
            mc.gameMode.useItem(p, InteractionHand.OFF_HAND);
            rocketCooldown = 25;
            return;
        }
        for (int i = 0; i < 9; i++) {
            if (p.getInventory().getItem(i).is(Items.FIREWORK_ROCKET)) {
                int previous = p.getInventory().getSelectedSlot();
                p.getInventory().setSelectedSlot(i);
                mc.gameMode.useItem(p, InteractionHand.MAIN_HAND);
                p.getInventory().setSelectedSlot(previous);
                rocketCooldown = 25;
                return;
            }
        }
    }
}
