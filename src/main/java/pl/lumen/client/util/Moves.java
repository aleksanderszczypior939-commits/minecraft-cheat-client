package pl.lumen.client.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;

/** Reads the movement keys and turns them into a direction in the world. */
public final class Moves {
    private Moves() {}

    /** Horizontal unit vector {x, z} the keys ask for, or null when no direction key is held. */
    public static double[] direction(float yawDegrees) {
        Options o = Minecraft.getInstance().options;
        double forward = (o.keyUp.isDown() ? 1 : 0) - (o.keyDown.isDown() ? 1 : 0);
        double strafe = (o.keyLeft.isDown() ? 1 : 0) - (o.keyRight.isDown() ? 1 : 0);
        if (forward == 0 && strafe == 0) return null;
        double yaw = Math.toRadians(yawDegrees);
        double x = -Math.sin(yaw) * forward + Math.cos(yaw) * strafe;
        double z = Math.cos(yaw) * forward + Math.sin(yaw) * strafe;
        double len = Math.sqrt(x * x + z * z);
        return new double[] {x / len, z / len};
    }

    public static boolean moving() { return direction(0) != null; }
}
