package pl.lumen.client.gfx;

import pl.lumen.client.core.MathUtil;

/** A value that glides towards its target, independent of frame rate. */
public final class Anim {
    private float value;
    private float target;

    public Anim(float start) { value = start; target = start; }

    public void to(float t) { target = t; }
    public void snap(float v) { value = v; target = v; }
    public float get() { return value; }
    public float target() { return target; }

    public float update(float seconds, float speed) {
        value = MathUtil.approach(value, target, speed, seconds);
        return value;
    }
}
