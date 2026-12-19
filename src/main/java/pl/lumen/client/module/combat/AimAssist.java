package pl.lumen.client.module.combat;

import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.util.*;

public final class AimAssist extends Module {
    private final TargetFilter filter = new TargetFilter();
    private final Setting.Number range = add(new Setting.Number("Range", "Distance in blocks", 4.5, 1.0, 8.0, 0.1));
    private final Setting.Number fov = add(new Setting.Number("FOV", "Only assists with targets inside this view cone", 70, 10, 180, 5));
    private final Setting.Number speed = add(new Setting.Number("Speed", "Maximum degrees per tick", 6, 1, 30, 0.5));
    private final Setting.Number strength = add(new Setting.Number("Smoothing", "Fraction of the remaining angle covered per tick", 0.3, 0.05, 1.0, 0.05));
    private final Setting.Bool onlyAttacking = add(new Setting.Bool("Only while attacking", "Assist only while the attack key is held", true));

    public AimAssist() {
        super("aimassist", "Aim Assist", "Gently pulls the view towards nearby targets.", Category.COMBAT, true);
        filter.all().forEach(this::add);
    }

    @Override protected void onEnable() { listen(Events.Tick.class, e -> tick()); }

    private void tick() {
        var mc = Mc.mc();
        if (!Combat.canInteract()) return;
        if (onlyAttacking.get() && !mc.options.keyAttack.isDown()) return;
        List<LivingEntity> found = Targets.find(range.get(), fov.get() * 2, filter, false, Targets.Priority.ANGLE);
        if (found.isEmpty()) return;
        var p = mc.player;
        float[] want = Targets.rotationTo(found.get(0));
        float dy = MathUtil.wrapDegrees(want[0] - p.getYRot()), dp = want[1] - p.getXRot();
        float max = speed.asFloat();
        float k = strength.asFloat();
        p.setYRot(p.getYRot() + (float) MathUtil.clamp(dy * k, -max, max));
        p.setXRot((float) MathUtil.clamp(p.getXRot() + MathUtil.clamp(dp * k, -max, max), -90, 90));
    }
}
