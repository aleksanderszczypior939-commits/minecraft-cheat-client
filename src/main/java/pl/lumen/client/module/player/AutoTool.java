package pl.lumen.client.module.player;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.util.*;

public final class AutoTool extends Module {
    private final Setting.Bool weapons = add(new Setting.Bool("Weapons", "Also pick the strongest weapon when attacking", true));
    private final Setting.Bool back = add(new Setting.Bool("Switch back", "Return to the previous slot when you stop", true));
    private int previous = -1;

    public AutoTool() {
        super("autotool", "Auto Tool", "Selects the best hotbar item for the block or mob you hit.", Category.PLAYER, true);
    }

    @Override protected void onEnable() { listen(Events.Tick.class, e -> tick()); }
    @Override protected void onDisable() { previous = -1; }

    static double damage(ItemStack stack) {
        ItemAttributeModifiers mods = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        double total = 0;
        for (var entry : mods.modifiers()) {
            if (entry.attribute().equals(Attributes.ATTACK_DAMAGE)) total += entry.modifier().amount();
        }
        return total;
    }

    private void tick() {
        var mc = Mc.mc();
        var p = mc.player;
        if (p == null || mc.screen != null) return;
        var inv = p.getInventory();
        if (!mc.options.keyAttack.isDown()) {
            if (previous >= 0 && back.get()) inv.setSelectedSlot(previous);
            previous = -1;
            return;
        }
        HitResult hit = mc.hitResult;
        int best = -1;
        if (hit instanceof BlockHitResult bhr && hit.getType() == HitResult.Type.BLOCK) {
            BlockState state = mc.level.getBlockState(bhr.getBlockPos());
            float bestSpeed = inv.getItem(inv.getSelectedSlot()).getDestroySpeed(state);
            boolean bestCorrect = inv.getItem(inv.getSelectedSlot()).isCorrectToolForDrops(state);
            for (int i = 0; i < 9; i++) {
                ItemStack s = inv.getItem(i);
                float speed = s.getDestroySpeed(state);
                boolean correct = s.isCorrectToolForDrops(state);
                if ((correct && !bestCorrect) || (correct == bestCorrect && speed > bestSpeed + 0.01f)) {
                    best = i; bestSpeed = speed; bestCorrect = correct;
                }
            }
        } else if (weapons.get() && mc.crosshairPickEntity instanceof LivingEntity) {
            double bestDamage = damage(inv.getItem(inv.getSelectedSlot()));
            for (int i = 0; i < 9; i++) {
                double d = damage(inv.getItem(i));
                if (d > bestDamage + 0.01) { best = i; bestDamage = d; }
            }
        }
        if (best >= 0 && best != inv.getSelectedSlot()) {
            if (previous < 0) previous = inv.getSelectedSlot();
            inv.setSelectedSlot(best);
        }
    }
}
