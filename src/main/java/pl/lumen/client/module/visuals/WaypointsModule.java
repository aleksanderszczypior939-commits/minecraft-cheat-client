package pl.lumen.client.module.visuals;

import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.world.phys.Vec3;
import pl.lumen.client.Lumen;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.util.*;

public final class WaypointsModule extends Module {
    private final Setting.Number range = add(new Setting.Number("Max distance", "Hide waypoints further away than this", 5000, 100, 30000, 100));
    private final Setting.Bool beam = add(new Setting.Bool("Beam", "Draw a vertical beam", true));
    private final Setting.Number scale = add(new Setting.Number("Text scale", "", 0.6, 0.3, 1.5, 0.05));

    public WaypointsModule() {
        super("waypoints", "Waypoints", "Shows your saved waypoints in the world. Manage them in the menu.", Category.VISUALS, false);
    }

    /** Identifies the save or server the player is in. */
    public static String worldId() {
        var mc = Mc.mc();
        var server = mc.getSingleplayerServer();
        if (server != null) return "sp:" + server.getWorldData().getLevelName();
        ServerData data = mc.getCurrentServer();
        return "mp:" + (data == null ? "unknown" : data.ip);
    }

    public static String dimensionId() {
        var level = Mc.level();
        return level == null ? "unknown" : level.dimension().identifier().getPath();
    }

    @Override protected void onEnable() {
        listen(Events.Render3D.class, e -> {
            var me = Mc.player();
            if (me == null) return;
            Vec3 eye = me.getEyePosition(e.partialTick());
            for (Waypoints.Waypoint w : Lumen.waypoints().in(worldId(), dimensionId())) {
                Vec3 at = new Vec3(w.x() + 0.5, w.y() + 1.2, w.z() + 0.5);
                double dist = at.distanceTo(eye);
                if (dist > range.get()) continue;
                int c = w.color() | 0xFF000000;
                Vec3 label = at;
                if (dist > 48) label = eye.add(at.subtract(eye).normalize().scale(48));
                Gizmo3d.text(w.name() + "  " + Math.round(dist) + "m", label, c, scale.asFloat(), true);
                if (beam.get()) Gizmo3d.line(new Vec3(w.x() + 0.5, w.y(), w.z() + 0.5), new Vec3(w.x() + 0.5, w.y() + 40, w.z() + 0.5), Colors.fade(c, 0.7f), 2f, true);
            }
        });
    }
}
