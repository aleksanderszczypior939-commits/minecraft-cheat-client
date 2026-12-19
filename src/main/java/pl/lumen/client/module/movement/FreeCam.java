package pl.lumen.client.module.movement;

import net.minecraft.world.phys.Vec3;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.util.*;

public final class FreeCam extends Module {
    private static volatile FreeCam instance;
    private final Setting.Number speed = add(new Setting.Number("Speed", "Camera speed in blocks per second", 12, 2, 60, 1));
    private final Setting.Bool freeze = add(new Setting.Bool("Freeze player", "Keep your character standing still while the camera flies", true));
    private double x, y, z, px, py, pz;
    private float yaw, pitch;

    public FreeCam() {
        super("freecam", "Free Cam", "Detaches the camera so you can fly around while your character stays put.", Category.MOVEMENT, false);
    }

    public static boolean cameraActive() { return instance != null && Mc.inWorld(); }
    public static boolean freezesPlayer() { return cameraActive() && instance.freeze.get(); }
    public static Vec3 position(float partial) {
        FreeCam f = instance;
        return new Vec3(f.px + (f.x - f.px) * partial, f.py + (f.y - f.py) * partial, f.pz + (f.z - f.pz) * partial);
    }
    public static float yaw() { return instance.yaw; }
    public static float pitch() { return instance.pitch; }

    public static void turn(double dyaw, double dpitch) {
        FreeCam f = instance;
        f.yaw += (float) (dyaw * 0.15);
        f.pitch = (float) MathUtil.clamp(f.pitch + dpitch * 0.15, -90, 90);
    }

    private void snapToPlayer() {
        var p = Mc.player();
        if (p == null) return;
        Vec3 eye = p.getEyePosition();
        x = px = eye.x; y = py = eye.y; z = pz = eye.z;
        yaw = p.getYRot();
        pitch = p.getXRot();
    }

    @Override protected void onEnable() {
        snapToPlayer();
        instance = this;
        listen(Events.WorldJoin.class, e -> snapToPlayer());
        listen(Events.Tick.class, e -> {
            px = x; py = y; pz = z;
            var o = Mc.mc().options;
            double step = speed.get() / 20.0;
            double[] dir = Moves.direction(yaw);
            if (dir != null) {
                // the keys give a horizontal direction; add the pitch so looking up flies up
                double cosP = Math.cos(Math.toRadians(pitch));
                boolean back = o.keyDown.isDown() && !o.keyUp.isDown();
                double sign = back ? -1 : 1;
                boolean forwardOnly = !o.keyLeft.isDown() && !o.keyRight.isDown();
                x += dir[0] * step;
                z += dir[1] * step;
                if (forwardOnly) y += -Math.sin(Math.toRadians(pitch)) * step * sign;
                else if (cosP < 0) y += 0;
            }
            if (o.keyJump.isDown()) y += step;
            if (o.keyShift.isDown()) y -= step;
        });
    }

    @Override protected void onDisable() {
        if (instance == this) instance = null;
    }
}
