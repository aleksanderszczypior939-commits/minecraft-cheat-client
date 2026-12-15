package pl.lumen.client.core;

/**
 * Position of a HUD element stored as a fraction of the free space, so it keeps its
 * place (and stays on screen) when the window or GUI scale changes.
 */
public final class HudLayout {
    private HudLayout() {}

    public static int resolve(double fraction, int screen, int size) {
        return (int) Math.round(MathUtil.clamp(fraction, 0, 1) * Math.max(0, screen - size));
    }

    public static double toFraction(double pixel, int screen, int size) {
        int free = screen - size;
        return free <= 0 ? 0 : MathUtil.clamp(pixel / free, 0, 1);
    }

    /** Snaps to the screen edges and centre when within {@code range} pixels. */
    public static int snap(int pos, int screen, int size, int margin, int range) {
        int[] targets = {margin, (screen - size) / 2, screen - size - margin};
        for (int t : targets) if (Math.abs(pos - t) <= range) return t;
        return pos;
    }
}
