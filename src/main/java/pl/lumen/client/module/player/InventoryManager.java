package pl.lumen.client.module.player;

import java.util.Arrays;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.util.*;

/** Keeps the inventory tidy: best armor, empty hotbar slots refilled, junk dropped. */
public final class InventoryManager extends Module {
    private final Setting.Bool armor = add(new Setting.Bool("Auto armor", "Wear the best armor you carry", true));
    private final Setting.Bool refill = add(new Setting.Bool("Refill hotbar", "Replace an emptied hotbar slot with the same item", true));
    private final Setting.Bool junk = add(new Setting.Bool("Drop junk", "Throw away the items listed below", false));
    private final Setting.Text junkList = add(new Setting.Text("Junk items", "Item ids separated by commas", "rotten_flesh,spider_eye,poisonous_potato", 120));
    private final Setting.Number delay = add(new Setting.Number("Delay (ticks)", "Ticks between actions", 4, 1, 20, 1));
    private int cooldown;
    private final ItemStack[] lastHotbar = new ItemStack[9];

    public InventoryManager() {
        super("inventory", "Inventory Manager", "Wears the best armor, refills the hotbar and drops junk.", Category.PLAYER, true);
        junkList.visibleWhen(junk::get);
    }

    @Override protected void onEnable() {
        Arrays.fill(lastHotbar, ItemStack.EMPTY);
        listen(Events.Tick.class, e -> tick());
    }

    static double armorScore(ItemStack stack) {
        ItemAttributeModifiers mods = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        double score = 0;
        for (var entry : mods.modifiers()) {
            if (entry.attribute().equals(Attributes.ARMOR)) score += entry.modifier().amount();
            else if (entry.attribute().equals(Attributes.ARMOR_TOUGHNESS)) score += entry.modifier().amount() * 0.25;
        }
        if (stack.isDamageableItem() && stack.getMaxDamage() > 0) score += 0.01 * (1.0 - stack.getDamageValue() / (double) stack.getMaxDamage());
        return score;
    }

    private static EquipmentSlot armorSlot(ItemStack stack) {
        var eq = stack.get(DataComponents.EQUIPPABLE);
        if (eq == null) return null;
        EquipmentSlot slot = eq.slot();
        return slot == EquipmentSlot.HEAD || slot == EquipmentSlot.CHEST || slot == EquipmentSlot.LEGS || slot == EquipmentSlot.FEET ? slot : null;
    }

    private void click(int slot, int button, ClickType type) {
        var mc = Mc.mc();
        mc.gameMode.handleInventoryMouseClick(mc.player.inventoryMenu.containerId, slot, button, type, mc.player);
    }

    private void tick() {
        var mc = Mc.mc();
        var p = mc.player;
        if (p == null || mc.gameMode == null) return;
        var menu = p.inventoryMenu;
        if (p.containerMenu != menu || !menu.getCarried().isEmpty()) return;
        // remember what the hotbar held, to refill emptied slots
        if (cooldown > 0) { cooldown--; return; }
        if (armor.get() && equipArmor(p, menu)) { cooldown = delay.asInt(); return; }
        if (refill.get() && refillHotbar(p, menu)) { cooldown = delay.asInt(); return; }
        if (junk.get() && dropJunk(menu)) { cooldown = delay.asInt(); return; }
        for (int i = 0; i < 9; i++) lastHotbar[i] = p.getInventory().getItem(i).copy();
    }

    private boolean equipArmor(net.minecraft.client.player.LocalPlayer p, net.minecraft.world.inventory.AbstractContainerMenu menu) {
        for (EquipmentSlot target : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            int armorIndex = 5 + switch (target) { case HEAD -> 0; case CHEST -> 1; case LEGS -> 2; default -> 3; };
            ItemStack worn = menu.getSlot(armorIndex).getItem();
            double wornScore = worn.isEmpty() ? -1 : armorScore(worn);
            int bestSlot = -1;
            double best = wornScore;
            for (int i = 9; i <= 44; i++) {
                ItemStack s = menu.getSlot(i).getItem();
                if (s.isEmpty() || armorSlot(s) != target) continue;
                double score = armorScore(s);
                if (score > best + 0.005) { best = score; bestSlot = i; }
            }
            if (bestSlot < 0) continue;
            if (!worn.isEmpty()) click(armorIndex, 0, ClickType.QUICK_MOVE); // take the old piece off first
            else click(bestSlot, 0, ClickType.QUICK_MOVE);
            return true;
        }
        return false;
    }

    private boolean refillHotbar(net.minecraft.client.player.LocalPlayer p, net.minecraft.world.inventory.AbstractContainerMenu menu) {
        for (int i = 0; i < 9; i++) {
            if (!p.getInventory().getItem(i).isEmpty() || lastHotbar[i].isEmpty()) continue;
            for (int s = 9; s <= 35; s++) {
                ItemStack candidate = menu.getSlot(s).getItem();
                if (!candidate.isEmpty() && candidate.getItem() == lastHotbar[i].getItem()) {
                    click(s, i, ClickType.SWAP);
                    lastHotbar[i] = ItemStack.EMPTY;
                    return true;
                }
            }
            lastHotbar[i] = ItemStack.EMPTY;
        }
        return false;
    }

    private boolean dropJunk(net.minecraft.world.inventory.AbstractContainerMenu menu) {
        List<String> ids = Arrays.stream(junkList.get().split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
        if (ids.isEmpty()) return false;
        for (int i = 9; i <= 44; i++) {
            ItemStack s = menu.getSlot(i).getItem();
            if (s.isEmpty()) continue;
            String path = BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
            if (ids.contains(path)) {
                click(i, 1, ClickType.THROW);
                return true;
            }
        }
        return false;
    }
}
