package pl.lumen.client.module.player;

import java.util.Set;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.util.*;

public final class AutoEat extends Module {
    private static final Set<String> BAD = Set.of("rotten_flesh", "spider_eye", "poisonous_potato", "pufferfish", "chicken", "chorus_fruit", "suspicious_stew", "enchanted_golden_apple");
    private final Setting.Number hunger = add(new Setting.Number("Eat at", "Eat when food is at or below this many points (20 = full)", 14, 2, 19, 1));
    private boolean eating;
    private int eatTicks, previousSlot;

    public AutoEat() {
        super("autoeat", "Auto Eat", "Eats food from your hotbar when you are hungry.", Category.PLAYER, true);
    }

    @Override protected void onEnable() { listen(Events.PreTick.class, e -> tick()); }

    @Override protected void onDisable() { stop(); }

    private static boolean isFood(ItemStack s) {
        return !s.isEmpty() && s.has(DataComponents.FOOD) && s.has(DataComponents.CONSUMABLE) && !BAD.contains(BuiltInRegistries.ITEM.getKey(s.getItem()).getPath());
    }

    private void stop() {
        var mc = Mc.mc();
        if (eating && mc.player != null) {
            mc.options.keyUse.setDown(false);
            mc.player.getInventory().setSelectedSlot(previousSlot);
        }
        eating = false;
        eatTicks = 0;
    }

    private void tick() {
        var mc = Mc.mc();
        var p = mc.player;
        if (p == null || mc.gameMode == null) return;
        if (eating) {
            eatTicks++;
            mc.options.keyUse.setDown(true);
            boolean done = eatTicks > 4 && !p.isUsingItem();
            if (done || eatTicks > 90 || mc.screen != null || !p.getFoodData().needsFood()) stop();
            return;
        }
        if (mc.screen != null || p.isUsingItem() || p.getAbilities().instabuild) return;
        if (p.getFoodData().getFoodLevel() > hunger.get() || !p.getFoodData().needsFood()) return;
        int best = -1;
        float bestValue = -1;
        for (int i = 0; i < 9; i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (!isFood(s)) continue;
            var food = s.get(DataComponents.FOOD);
            float value = food.saturation() + food.nutrition() * 0.1f;
            if (value > bestValue) { bestValue = value; best = i; }
        }
        if (best < 0) return;
        previousSlot = p.getInventory().getSelectedSlot();
        p.getInventory().setSelectedSlot(best);
        eating = true;
        eatTicks = 0;
    }
}
