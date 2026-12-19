package pl.lumen.client.module.world;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import pl.lumen.client.Lumen;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.gfx.Theme;
import pl.lumen.client.util.*;

public final class DamageIndicator extends Module {
    private record Popup(Vec3 at, String text, int color, long born) {}

    private final Setting.Bool healing = add(new Setting.Bool("Healing", "Also show healing", true));
    private final Setting.Number scale = add(new Setting.Number("Scale", "Text size", 0.6, 0.3, 1.5, 0.05));
    private final Setting.Number life = add(new Setting.Number("Duration (s)", "", 1.2, 0.5, 4.0, 0.1));
    private final Map<Integer, Float> health = new HashMap<>();
    private final List<Popup> popups = new ArrayList<>();

    public DamageIndicator() {
        super("damageindicator", "Damage Indicator", "Floating numbers when entities take damage.", Category.WORLD, false);
    }

    @Override protected void onEnable() {
        health.clear();
        listen(Events.Tick.class, e -> tick());
        listen(Events.Render3D.class, e -> {
            long now = Lumen.now();
            popups.removeIf(p -> now - p.born() > life.get() * 1000);
            for (Popup p : popups) {
                float age = (now - p.born()) / (float) (life.get() * 1000);
                Vec3 at = p.at().add(0, age * 0.9, 0);
                Gizmo3d.text(p.text(), at, Colors.fade(p.color(), 1f - age * age), scale.asFloat(), true);
            }
        });
        listen(Events.WorldLeave.class, e -> { health.clear(); popups.clear(); });
    }

    @Override protected void onDisable() { health.clear(); popups.clear(); }

    private void tick() {
        var level = Mc.level();
        var me = Mc.player();
        if (level == null || me == null) return;
        Map<Integer, Float> now = new HashMap<>();
        for (Entity e : level.entitiesForRendering()) {
            if (!(e instanceof LivingEntity le) || me.distanceTo(e) > 48) continue;
            float hp = le.getHealth() + le.getAbsorptionAmount();
            Float old = health.get(e.getId());
            now.put(e.getId(), hp);
            if (old == null || Math.abs(hp - old) < 0.4f) continue;
            if (hp < old) popups.add(new Popup(e.position().add(0, e.getBbHeight() + 0.2, 0), String.format("-%.1f", old - hp), Theme.DANGER, Lumen.now()));
            else if (healing.get()) popups.add(new Popup(e.position().add(0, e.getBbHeight() + 0.2, 0), String.format("+%.1f", hp - old), Theme.OK, Lumen.now()));
        }
        health.clear();
        health.putAll(now);
        if (popups.size() > 60) popups.subList(0, popups.size() - 60).clear();
    }
}
