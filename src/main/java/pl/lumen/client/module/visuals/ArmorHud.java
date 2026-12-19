package pl.lumen.client.module.visuals;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.gfx.Draw;
import pl.lumen.client.gfx.Theme;
import pl.lumen.client.hud.HudModule;
import pl.lumen.client.util.Mc;

public final class ArmorHud extends HudModule {
    private final Setting.Mode layout = add(new Setting.Mode("Layout", "Direction of the list", "Vertical", "Vertical", "Horizontal"));
    private final Setting.Bool durability = add(new Setting.Bool("Durability", "Show percentage of durability left", true));
    private final Setting.Bool offhand = add(new Setting.Bool("Offhand", "Include the offhand item", false));

    public ArmorHud() {
        super("armorhud", "Armor HUD", "Shows your armor with its durability.", 0.70, 0.30);
    }

    private ItemStack[] stacks(boolean preview) {
        var p = Mc.player();
        if (preview || p == null) return new ItemStack[] {Items.DIAMOND_HELMET.getDefaultInstance(), Items.DIAMOND_CHESTPLATE.getDefaultInstance(), Items.IRON_LEGGINGS.getDefaultInstance(), Items.IRON_BOOTS.getDefaultInstance()};
        ItemStack[] base = {p.getItemBySlot(EquipmentSlot.HEAD), p.getItemBySlot(EquipmentSlot.CHEST), p.getItemBySlot(EquipmentSlot.LEGS), p.getItemBySlot(EquipmentSlot.FEET)};
        if (!offhand.get()) return base;
        return new ItemStack[] {base[0], base[1], base[2], base[3], p.getOffhandItem()};
    }

    private boolean vertical() { return layout.is("Vertical"); }
    private int cell(Draw d) { return durability.get() ? 46 : 22; }

    @Override public int width(Draw d, boolean preview) {
        int n = stacks(preview).length;
        return vertical() ? (durability.get() ? 54 : 26) : n * cell(d) + 6;
    }

    @Override public int height(Draw d, boolean preview) {
        int n = stacks(preview).length;
        return vertical() ? n * 20 + 6 : 26;
    }

    @Override
    public void draw(Draw d, boolean preview, float partial) {
        panel(d, width(d, preview), height(d, preview));
        ItemStack[] stacks = stacks(preview);
        for (int i = 0; i < stacks.length; i++) {
            int x = vertical() ? 4 : 4 + i * cell(d), y = vertical() ? 3 + i * 20 : 4;
            ItemStack s = stacks[i];
            if (s.isEmpty()) {
                d.round(x + 1, y + 1, 14, 14, 3, 0x22FFFFFF);
                continue;
            }
            d.g.renderItem(s, x, y);
            if (durability.get() && s.isDamageableItem() && s.getMaxDamage() > 0) {
                float left = 1f - s.getDamageValue() / (float) s.getMaxDamage();
                d.text(Math.round(left * 100) + "%", x + 19, y + 4, Colors.mix(Theme.DANGER, Theme.OK, left));
            }
        }
    }
}
