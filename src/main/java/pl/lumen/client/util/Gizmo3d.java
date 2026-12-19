package pl.lumen.client.util;

import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** World-space drawing through the game's gizmo system. Call only while world rendering. */
public final class Gizmo3d {
    private Gizmo3d() {}

    /** Bounding box of the entity at its interpolated position. */
    public static AABB box(Entity e, float partial) {
        Vec3 now = e.position();
        Vec3 at = e.getPosition(partial);
        return e.getBoundingBox().move(at.x - now.x, at.y - now.y, at.z - now.z);
    }

    public static void box(AABB box, int color, float width, int fillColor, boolean onTop) {
        GizmoStyle style = fillColor != 0 ? GizmoStyle.strokeAndFill(color, width, fillColor) : GizmoStyle.stroke(color, width);
        var props = Gizmos.cuboid(box, style);
        if (onTop) props.setAlwaysOnTop();
    }

    public static void line(Vec3 a, Vec3 b, int color, float width, boolean onTop) {
        var props = Gizmos.line(a, b, color, width);
        if (onTop) props.setAlwaysOnTop();
    }

    public static void text(String text, Vec3 at, int color, float scale, boolean onTop) {
        var props = Gizmos.billboardText(text, at, TextGizmo.Style.forColorAndCentered(color).withScale(scale));
        if (onTop) props.setAlwaysOnTop();
    }
}
