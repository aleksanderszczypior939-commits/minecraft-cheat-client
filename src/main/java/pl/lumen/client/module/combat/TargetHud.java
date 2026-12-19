package pl.lumen.client.module.combat;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import pl.lumen.client.Lumen;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.gfx.Anim;
import pl.lumen.client.gfx.Draw;
import pl.lumen.client.gfx.Theme;
import pl.lumen.client.hud.HudModule;
import pl.lumen.client.util.Mc;

public final class TargetHud extends HudModule {
    private final Setting.Number hold = add(new Setting.Number("Hold (s)", "How long the last target stays on screen", 4, 1, 15, 1));
    private LivingEntity target;
    private long seen;
    private final Anim bar = new Anim(1f);

    public TargetHud() {
        super("targethud", "Target HUD", "Shows health and distance of the entity you fight or aim at.", 0.5, 0.62);
    }

    @Override protected void onEnable() {
        listen(Events.Attack.class, e -> { if (e.target() instanceof LivingEntity le) remember(le); });
        listen(Events.Tick.class, e -> {
            Entity looked = Mc.mc().crosshairPickEntity;
            if (looked instanceof LivingEntity le && le.isAlive()) remember(le);
            if (target != null && (target.isRemoved() || Lumen.now() - seen > hold.get() * 1000)) target = null;
        });
    }

    @Override protected void onDisable() { target = null; }

    private void remember(LivingEntity e) { target = e; seen = Lumen.now(); }

    @Override public int width(Draw d, boolean preview) { return 150; }
    @Override public int height(Draw d, boolean preview) { return 44; }

    @Override
    public void draw(Draw d, boolean preview, float partial) {
        String name; float health, max; int armor; double dist;
        if (preview || target == null) {
            if (!preview) return;
            name = "Steve"; health = 14; max = 20; armor = 12; dist = 3.4;
        } else {
            name = target.getName().getString();
            health = target.getHealth();
            max = Math.max(1f, target.getMaxHealth());
            armor = target.getArmorValue();
            dist = Mc.player().distanceTo(target);
        }
        int w = width(d, preview), h = height(d, preview);
        panel(d, w, h);
        d.text(d.fit(name, w - 60, true), 10, 7, Theme.TEXT, true);
        d.right(String.format("%.1fm", dist), w - 10, 7, Theme.DIM, false);
        float frac = (float) MathUtil.clamp(health / max, 0, 1);
        bar.to(frac);
        float shown = bar.update(0.016f, 10f);
        d.round(10, 22, w - 20, 7, 3, Theme.TRACK);
        int hc = Colors.mix(Theme.DANGER, Theme.OK, frac);
        d.round(10, 22, Math.max(5, Math.round((w - 20) * shown)), 7, 3, hc);
        d.text(String.format("%.1f / %.0f", health, max), 10, 32, Theme.DIM);
        d.right("Armor " + armor, w - 10, 32, Theme.DIM, false);
    }
}
