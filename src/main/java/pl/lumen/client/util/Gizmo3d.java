package pl.lumen.client.util;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import pl.lumen.client.core.Colors;
import pl.lumen.client.gfx.Draw;

/**
 * World-space drawing. Modules queue boxes, lines and text during world rendering ({@code Events.Render3D});
 * the queue is projected to the screen and drawn with the GUI renderer in {@link #flush}.
 *
 * <p>This does not use the game's gizmo renderer: that one could not be shown to work in the automated
 * tests, while the GUI renderer is verified by screenshots.
 */
public final class Gizmo3d {
    private Gizmo3d() {}

    private record Line(Vec3 a, Vec3 b, int color, float width, boolean onTop) {}
    private record Box(AABB box, int color, float width, int fill, boolean onTop) {}
    private record Label(String text, Vec3 at, int color, float scale, boolean onTop) {}

    private static final int MAX_FILLS = 6000;
    private static final double NEAR = 0.05;
    private static final List<Line> LINES = new ArrayList<>();
    private static final List<Box> BOXES = new ArrayList<>();
    private static final List<Label> LABELS = new ArrayList<>();
    private static double projX = 0, projY = 0;
    private static int fills;
    // camera of the current flush
    private static Vec3 camPos = Vec3.ZERO;
    private static float fx, fy, fz, ux, uy, uz, lx, ly, lz;
    private static int sw, sh;

    /** Bounding box of the entity at its interpolated position. */
    public static AABB box(Entity e, float partial) {
        Vec3 now = e.position();
        Vec3 at = e.getPosition(partial);
        return e.getBoundingBox().move(at.x - now.x, at.y - now.y, at.z - now.z);
    }

    public static void beginFrame() {
        LINES.clear();
        BOXES.clear();
        LABELS.clear();
    }

    /** Remembers the focal lengths of the projection matrix the game renders the world with. */
    public static void captureProjection(Matrix4f... matrices) {
        for (Matrix4f m : matrices) {
            if (m != null && Math.abs(m.m23() + 1f) < 1e-3f && Math.abs(m.m33()) < 1e-3f) {
                projX = m.m00();
                projY = m.m11();
                return;
            }
        }
    }

    public static void box(AABB box, int color, float width, int fillColor, boolean onTop) {
        BOXES.add(new Box(box, color, width, fillColor, onTop));
    }

    public static void line(Vec3 a, Vec3 b, int color, float width, boolean onTop) {
        LINES.add(new Line(a, b, color, width, onTop));
    }

    public static void text(String text, Vec3 at, int color, float scale, boolean onTop) {
        LABELS.add(new Label(text, at, color, scale, onTop));
    }

    public static int queued() { return LINES.size() + BOXES.size() + LABELS.size(); }

    // ------------------------------------------------------------------ projection

    private static void camera(Draw d) {
        Minecraft mc = Minecraft.getInstance();
        Camera c = mc.gameRenderer.getMainCamera();
        camPos = c.position();
        var f = c.forwardVector();
        var u = c.upVector();
        var l = c.leftVector();
        fx = f.x(); fy = f.y(); fz = f.z();
        ux = u.x(); uy = u.y(); uz = u.z();
        lx = l.x(); ly = l.y(); lz = l.z();
        sw = d.g.guiWidth();
        sh = d.g.guiHeight();
        if (projX == 0 || projY == 0) {
            double fov = Math.toRadians(mc.options.fov().get());
            projY = 1.0 / Math.tan(fov / 2);
            projX = projY / ((double) mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getHeight()));
        }
    }

    /** Camera space: x to the left, y up, z forward. */
    private static double[] toCamera(Vec3 p) {
        double dx = p.x - camPos.x, dy = p.y - camPos.y, dz = p.z - camPos.z;
        return new double[] {dx * lx + dy * ly + dz * lz, dx * ux + dy * uy + dz * uz, dx * fx + dy * fy + dz * fz};
    }

    private static int[] screen(double[] c) {
        double ndcX = -c[0] / c[2] * projX;
        double ndcY = c[1] / c[2] * projY;
        return new int[] {(int) Math.round((ndcX * 0.5 + 0.5) * sw), (int) Math.round((0.5 - ndcY * 0.5) * sh)};
    }

    /** Clips the segment to the part in front of the camera. @return null if nothing is in front. */
    private static double[][] clip(double[] a, double[] b) {
        if (a[2] < NEAR && b[2] < NEAR) return null;
        double[] p = a, q = b;
        if (a[2] < NEAR) p = lerp(a, b, (NEAR - a[2]) / (b[2] - a[2]));
        if (b[2] < NEAR) q = lerp(b, a, (NEAR - b[2]) / (a[2] - b[2]));
        return new double[][] {p, q};
    }

    private static double[] lerp(double[] a, double[] b, double t) {
        return new double[] {a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t};
    }

    private static boolean visible(Vec3 target) {
        var level = Mc.level();
        var me = Mc.player();
        if (level == null || me == null) return true;
        var hit = level.clip(new ClipContext(camPos, target, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, me));
        return hit.getType() == HitResult.Type.MISS || hit.getLocation().distanceToSqr(target) < 1.0;
    }

    // ------------------------------------------------------------------ drawing

    public static void flush(Draw d) {
        if (queued() == 0 || !Mc.inWorld()) return;
        camera(d);
        fills = 0;
        for (Box b : BOXES) drawBox(d, b);
        for (Line l : LINES) {
            if (!l.onTop() && !visible(l.a().add(l.b()).scale(0.5))) continue;
            segment(d, toCamera(l.a()), toCamera(l.b()), l.color(), l.width());
        }
        for (Label t : LABELS) drawLabel(d, t);
        beginFrame();
    }

    private static final int[][] EDGES = {{0, 1}, {2, 3}, {4, 5}, {6, 7}, {0, 2}, {1, 3}, {4, 6}, {5, 7}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};

    private static void drawBox(Draw d, Box b) {
        AABB a = b.box();
        double size = Math.max(a.getXsize(), Math.max(a.getYsize(), a.getZsize()));
        if (!b.onTop() && size <= 3 && !visible(a.getCenter())) return;
        double[][] c = new double[8][];
        for (int i = 0; i < 8; i++) {
            c[i] = toCamera(new Vec3((i & 1) == 0 ? a.minX : a.maxX, (i & 2) == 0 ? a.minY : a.maxY, (i & 4) == 0 ? a.minZ : a.maxZ));
        }
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE;
        boolean any = false;
        for (int[] e : EDGES) {
            double[][] s = clip(c[e[0]], c[e[1]]);
            if (s == null) continue;
            for (double[] p : s) {
                int[] px = screen(p);
                minX = Math.min(minX, px[0]); maxX = Math.max(maxX, px[0]);
                minY = Math.min(minY, px[1]); maxY = Math.max(maxY, px[1]);
                any = true;
            }
        }
        if (!any) return;
        if (b.fill() != 0 && Colors.alpha(b.fill()) > 0 && size <= 8) {
            int x0 = Math.max(0, minX), y0 = Math.max(0, minY), x1 = Math.min(sw, maxX), y1 = Math.min(sh, maxY);
            if (x1 > x0 && y1 > y0) d.g.fill(x0, y0, x1, y1, b.fill());
        }
        if (Colors.alpha(b.color()) == 0) return;
        for (int[] e : EDGES) segment(d, c[e[0]], c[e[1]], b.color(), b.width());
    }

    private static void drawLabel(Draw d, Label t) {
        if (!t.onTop() && !visible(t.at())) return;
        double[] c = toCamera(t.at());
        if (c[2] < NEAR) return;
        int[] p = screen(c);
        if (p[0] < -200 || p[0] > sw + 200 || p[1] < -50 || p[1] > sh + 50) return;
        float scale = Math.max(0.7f, Math.min(3.5f, t.scale() * 2.5f));
        d.g.pose().pushMatrix();
        d.g.pose().translate(p[0], p[1]);
        d.g.pose().scale(scale, scale);
        String s = t.text();
        d.textShadow(s, -d.width(s, false) / 2, -4, t.color(), false);
        d.g.pose().popMatrix();
    }

    private static void segment(Draw d, double[] a, double[] b, int color, float width) {
        double[][] s = clip(a, b);
        if (s == null || fills > MAX_FILLS) return;
        int[] p = screen(s[0]), q = screen(s[1]);
        // far outside the screen: skip instead of stepping through thousands of pixels
        if ((p[0] < -4000 && q[0] < -4000) || (p[0] > sw + 4000 && q[0] > sw + 4000)
                || (p[1] < -4000 && q[1] < -4000) || (p[1] > sh + 4000 && q[1] > sh + 4000)) return;
        fills += d.line(p[0], p[1], q[0], q[1], Math.max(1, Math.round(width * 0.5f)), color, sw, sh);
    }
}
