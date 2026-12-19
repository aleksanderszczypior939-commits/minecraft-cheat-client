package pl.lumen.client.module.visuals;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.util.*;

public final class ItemEsp extends EspBase {
    private final Setting.Bool labels = add(new Setting.Bool("Labels", "Show item name and count", true));

    public ItemEsp() { super("itemesp", "Item ESP", "Draws boxes around dropped items."); }

    @Override protected boolean accept(Entity e) { return e instanceof ItemEntity; }

    @Override protected void onEnable() {
        super.onEnable();
        listen(Events.Render3D.class, e -> {
            if (!labels.get()) return;
            var level = Mc.level();
            var me = Mc.player();
            if (level == null || me == null) return;
            for (Entity en : level.entitiesForRendering()) {
                if (!(en instanceof ItemEntity item) || me.distanceTo(en) > Math.min(range.get(), 32)) continue;
                Vec3 at = en.getPosition(e.partialTick()).add(0, en.getBbHeight() + 0.35, 0);
                var stack = item.getItem();
                Gizmo3d.text(stack.getHoverName().getString() + (stack.getCount() > 1 ? " x" + stack.getCount() : ""), at, 0xFFFFFFFF, 0.3f, walls.get());
            }
        });
    }
}
