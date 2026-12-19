package pl.lumen.client.module.misc;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import pl.lumen.client.Lumen;
import pl.lumen.client.core.EventBus;
import pl.lumen.client.core.Trackers;
import pl.lumen.client.event.Events;
import pl.lumen.client.util.Mc;

/** Collects session statistics all the time, whether or not the HUD element is shown. */
public final class SessionTracker {
    private SessionTracker() {}

    private static Entity lastTarget;
    private static long lastTargetAt;
    private static float lastHealth = -1;
    private static double lastX, lastY, lastZ;
    private static boolean wasDead;
    private static boolean havePos;

    public static void register(EventBus bus) {
        bus.subscribe(Events.Attack.class, e -> {
            Lumen.session().attacks++;
            lastTarget = e.target();
            lastTargetAt = Lumen.now();
        });
        bus.subscribe(Events.BlockBreak.class, e -> Lumen.session().blocksBroken++);
        bus.subscribe(Events.WorldJoin.class, e -> { lastHealth = -1; havePos = false; lastTarget = null; });
        bus.subscribe(Events.Tick.class, e -> tick());
    }

    private static void tick() {
        var p = Mc.player();
        if (p == null) return;
        Trackers.Session s = Lumen.session();
        float hp = p.getHealth();
        if (lastHealth >= 0 && hp < lastHealth) s.damageTaken += Math.round(lastHealth - hp);
        lastHealth = hp;
        boolean dead = p.isDeadOrDying();
        if (dead && !wasDead) s.deaths++;
        wasDead = dead;
        if (havePos) {
            double dx = p.getX() - lastX, dy = p.getY() - lastY, dz = p.getZ() - lastZ;
            double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (d < 20) s.distance += d; // teleports are not walking
        }
        lastX = p.getX(); lastY = p.getY(); lastZ = p.getZ();
        havePos = true;
        if (lastTarget != null) {
            if (lastTarget instanceof LivingEntity le && (le.isDeadOrDying() || le.isRemoved()) && Lumen.now() - lastTargetAt < 3000) {
                s.kills++;
                lastTarget = null;
            } else if (Lumen.now() - lastTargetAt >= 3000) {
                lastTarget = null;
            }
        }
    }
}
