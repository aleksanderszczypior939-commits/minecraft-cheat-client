package pl.lumen.client.module.combat;

import net.minecraft.world.phys.Vec3;

/** Shared by Velocity and Anti Knockback; the packet mixins ask it how to treat incoming motion. */
public final class Knockback {
    private Knockback() {}

    static volatile Velocity velocity;
    static volatile AntiKnockback anti;

    /** @return the motion to use instead of {@code incoming}, or null to leave it untouched */
    public static Vec3 scale(Vec3 current, Vec3 incoming) {
        if (anti != null) return current;
        Velocity v = velocity;
        if (v == null) return null;
        Vec3 delta = incoming.subtract(current);
        return current.add(delta.x * v.horizontal(), delta.y * v.vertical(), delta.z * v.horizontal());
    }
}
