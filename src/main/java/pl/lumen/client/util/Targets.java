package pl.lumen.client.util;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import pl.lumen.client.Lumen;
import pl.lumen.client.core.MathUtil;

/** Picks combat targets. Friends and the local player are never returned. */
public final class Targets {
    private Targets() {}

    public enum Priority { DISTANCE, HEALTH, ANGLE }

    public static boolean accepts(Entity e, TargetFilter f) {
        Minecraft mc = Mc.mc();
        if (!(e instanceof LivingEntity le) || e == mc.player || e instanceof ArmorStand) return false;
        if (!le.isAlive() || le.isDeadOrDying()) return false;
        if (le.isInvisible() && !f.invisible.get()) return false;
        if (le instanceof Player p) {
            if (!f.players.get() || p.isSpectator()) return false;
            return !Lumen.friends().contains(p.getGameProfile().name());
        }
        return le instanceof Enemy ? f.hostile.get() : f.passive.get();
    }

    /** Distance from the eyes to the closest point of the entity's hitbox. */
    public static double distance(Entity e) {
        Vec3 eye = Mc.player().getEyePosition();
        AABB b = e.getBoundingBox();
        double x = MathUtil.clamp(eye.x, b.minX, b.maxX), y = MathUtil.clamp(eye.y, b.minY, b.maxY), z = MathUtil.clamp(eye.z, b.minZ, b.maxZ);
        return eye.distanceTo(new Vec3(x, y, z));
    }

    public static float[] rotationTo(Entity e) {
        Vec3 eye = Mc.player().getEyePosition();
        Vec3 c = e.getBoundingBox().getCenter();
        return MathUtil.rotationTo(c.x - eye.x, c.y - eye.y, c.z - eye.z);
    }

    public static double angle(Entity e) {
        var p = Mc.player();
        return MathUtil.angleBetween(p.getYRot(), p.getXRot(), rotationTo(e));
    }

    public static List<LivingEntity> find(double range, double fov, TargetFilter filter, boolean throughWalls, Priority priority) {
        var level = Mc.level();
        var player = Mc.player();
        List<LivingEntity> out = new ArrayList<>();
        if (level == null || player == null) return out;
        for (Entity e : level.entitiesForRendering()) {
            if (!accepts(e, filter)) continue;
            LivingEntity le = (LivingEntity) e;
            if (distance(le) > range) continue;
            if (fov < 360 && angle(le) > fov / 2) continue;
            if (!throughWalls && !player.hasLineOfSight(le)) continue;
            out.add(le);
        }
        Comparator<LivingEntity> order = switch (priority) {
            case DISTANCE -> Comparator.comparingDouble(Targets::distance);
            case HEALTH -> Comparator.comparingDouble(LivingEntity::getHealth);
            case ANGLE -> Comparator.comparingDouble(Targets::angle);
        };
        out.sort(order);
        return out;
    }

    public static Priority priority(String name) {
        return switch (name) {
            case "Health" -> Priority.HEALTH;
            case "Angle" -> Priority.ANGLE;
            default -> Priority.DISTANCE;
        };
    }
}
