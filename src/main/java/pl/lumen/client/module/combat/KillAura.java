package pl.lumen.client.module.combat;

import java.util.List;
import java.util.Random;
import net.minecraft.world.entity.LivingEntity;
import pl.lumen.client.Lumen;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.util.*;

public final class KillAura extends Module {
    private final TargetFilter filter = new TargetFilter();
    private final Setting.Number range = add(new Setting.Number("Range", "Attack distance in blocks", 3.0, 1.0, 6.0, 0.1));
    private final Setting.Number fov = add(new Setting.Number("FOV", "Only targets inside this view cone (360 = all around)", 360, 30, 360, 10));
    private final Setting.Mode priority = add(new Setting.Mode("Priority", "Which target is chosen first", "Distance", "Distance", "Health", "Angle"));
    private final Setting.Mode rotate = add(new Setting.Mode("Rotation", "How the view turns towards the target", "Smooth", "None", "Smooth", "Instant"));
    private final Setting.Number turnSpeed = add(new Setting.Number("Turn speed", "Degrees per tick for Smooth rotation", 25, 5, 90, 1));
    private final Setting.Bool cooldown = add(new Setting.Bool("Wait for cooldown", "Attack only when the weapon is charged", true));
    private final Setting.Number minCps = add(new Setting.Number("Min CPS", "Clicks per second when cooldown is ignored", 8, 1, 20, 1));
    private final Setting.Number maxCps = add(new Setting.Number("Max CPS", "Clicks per second when cooldown is ignored", 12, 1, 20, 1));
    private final Setting.Bool walls = add(new Setting.Bool("Through walls", "Target entities that are not in line of sight", false));
    private final Setting.Bool swing = add(new Setting.Bool("Swing", "Play the arm swing", true));
    private final Trackers.Clicker clicker = new Trackers.Clicker(new Random());
    private LivingEntity target;

    public KillAura() {
        super("killaura", "KillAura", "Automatically attacks nearby targets.", Category.COMBAT, true);
        filter.all().forEach(this::add);
        minCps.visibleWhen(() -> !cooldown.get());
        maxCps.visibleWhen(() -> !cooldown.get());
        turnSpeed.visibleWhen(() -> rotate.is("Smooth"));
    }

    @Override public String suffix() { return target == null ? "" : target.getName().getString(); }

    @Override protected void onEnable() {
        listen(Events.Tick.class, e -> tick());
    }

    @Override protected void onDisable() { target = null; }

    private void tick() {
        target = null;
        if (!Combat.canInteract()) return;
        List<LivingEntity> found = Targets.find(range.get(), fov.get(), filter, walls.get(), Targets.priority(priority.get()));
        if (found.isEmpty()) return;
        target = found.get(0);
        var p = Mc.player();
        if (!rotate.is("None")) {
            float[] want = Targets.rotationTo(target);
            float step = rotate.is("Instant") ? 180f : turnSpeed.asFloat();
            p.setYRot(MathUtil.stepAngle(p.getYRot(), want[0], step));
            p.setXRot((float) MathUtil.clamp(MathUtil.stepAngle(p.getXRot(), want[1], step), -90, 90));
        }
        boolean ready = cooldown.get() ? p.getAttackStrengthScale(0.5f) >= 0.92f : clicker.ready(Lumen.now(), minCps.get(), maxCps.get());
        if (ready && Targets.distance(target) <= range.get()) Combat.attack(target, swing.get());
    }
}
