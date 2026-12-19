package pl.lumen.client.module.player;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.util.*;

public final class ChestStealer extends Module {
    private static final String[] VALUABLE = {"diamond", "netherite", "emerald", "gold", "totem", "elytra", "beacon", "enchanted", "ancient_debris", "shulker", "nether_star", "trident", "heart_of_the_sea"};
    private final Setting.Mode filter = add(new Setting.Mode("Take", "All items or only valuable ones", "All", "All", "Valuables"));
    private final Setting.Number delay = add(new Setting.Number("Delay (ticks)", "Ticks between items", 2, 1, 10, 1));
    private final Setting.Bool close = add(new Setting.Bool("Auto close", "Close the chest when nothing is left to take", true));
    private int cooldown, openId = -1;
    private final Map<Integer, Integer> attempts = new HashMap<>();

    public ChestStealer() {
        super("cheststealer", "Chest Stealer", "Quickly moves items out of an open chest or shulker box.", Category.PLAYER, true);
    }

    @Override protected void onEnable() { listen(Events.Tick.class, e -> tick()); }

    private boolean wanted(ItemStack s) {
        if (filter.is("All")) return true;
        String path = BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
        for (String v : VALUABLE) if (path.contains(v)) return true;
        return s.isEnchanted();
    }

    private void tick() {
        var mc = Mc.mc();
        var p = mc.player;
        if (p == null || mc.gameMode == null) return;
        AbstractContainerMenu menu = p.containerMenu;
        if (!(menu instanceof ChestMenu) && !(menu instanceof ShulkerBoxMenu)) { openId = -1; return; }
        if (menu.containerId != openId) { openId = menu.containerId; attempts.clear(); cooldown = 3; }
        if (cooldown-- > 0) return;
        for (Slot slot : menu.slots) {
            if (slot.container instanceof Inventory || !slot.hasItem() || !wanted(slot.getItem())) continue;
            int tries = attempts.merge(slot.index, 1, Integer::sum);
            if (tries > 2) continue; // inventory is probably full
            mc.gameMode.handleInventoryMouseClick(menu.containerId, slot.index, 0, ClickType.QUICK_MOVE, p);
            cooldown = delay.asInt() - 1;
            return;
        }
        if (close.get()) p.closeContainer();
    }
}
