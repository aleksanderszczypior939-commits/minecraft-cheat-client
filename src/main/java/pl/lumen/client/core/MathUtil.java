package pl.lumen.client.core;

/** Pure maths used by several modules. */
public final class MathUtil {
    private MathUtil() {}

    public static double clamp(double v, double min, double max) { return Math.max(min, Math.min(max, v)); }

    public static float wrapDegrees(float d) {
        float r = d % 360f;
        if (r >= 180f) r -= 360f;
        if (r < -180f) r += 360f;
        return r;
    }

    /** Minecraft yaw/pitch that looks along the given offset. */
    public static float[] rotationTo(double dx, double dy, double dz) {
        float yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90f;
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        return new float[] {wrapDegrees(yaw), (float) clamp(pitch, -90, 90)};
    }

    /** Moves {@code current} towards {@code target} by at most {@code maxStep} degrees, the short way round. */
    public static float stepAngle(float current, float target, float maxStep) {
        float delta = wrapDegrees(target - current);
        return current + Math.max(-maxStep, Math.min(maxStep, delta));
    }

    public static double angleBetween(float yaw, float pitch, float[] rotation) {
        double dy = wrapDegrees(rotation[0] - yaw);
        double dp = rotation[1] - pitch;
        return Math.sqrt(dy * dy + dp * dp);
    }

    /** Frame-rate independent exponential approach, used for all animations. */
    public static float approach(float current, float target, float speed, float seconds) {
        float next = target + (current - target) * (float) Math.exp(-speed * seconds);
        return Math.abs(next - target) < 0.001f ? target : next;
    }

    public static float easeOutCubic(float t) {
        float u = 1f - (float) clamp(t, 0, 1);
        return 1f - u * u * u;
    }
}
