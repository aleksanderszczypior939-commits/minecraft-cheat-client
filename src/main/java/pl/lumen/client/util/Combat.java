package pl.lumen.client.util;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;

public final class Combat {
    private Combat() {}

    public static void attack(Entity target, boolean swing) {
        var mc = Mc.mc();
        if (mc.gameMode == null || mc.player == null) return;
        mc.gameMode.attack(mc.player, target);
        if (swing) mc.player.swing(InteractionHand.MAIN_HAND);
    }

    public static boolean canInteract() {
        var mc = Mc.mc();
        return mc.player != null && mc.level != null && mc.screen == null && mc.gameMode != null && !mc.player.isSpectator();
    }
}
