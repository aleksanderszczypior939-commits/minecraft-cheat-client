package pl.lumen.client.module.visuals;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.util.*;

public final class Breadcrumbs extends Module {
    private final Setting.Number length = add(new Setting.Number("Length", "Points kept in the trail", 200, 20, 1000, 10));
    private final Setting.Number width = add(new Setting.Number("Line width", "", 3.0, 1.0, 6.0, 0.5));
    private final Setting.Color color = add(new Setting.Color("Color", "", 0xFF35C2FF));
    private final ArrayDeque<Vec3> points = new ArrayDeque<>();

    public Breadcrumbs() {
        super("breadcrumbs", "Breadcrumbs", "Leaves a trail behind you.", Category.VISUALS, false);
    }

    @Override protected void onEnable() {
        points.clear();
        listen(Events.Tick.class, e -> {
            var p = Mc.player();
            if (p == null) return;
            Vec3 now = p.position().add(0, 0.1, 0);
            if (points.isEmpty() || points.peekLast().distanceToSqr(now) > 0.04) points.addLast(now);
            while (points.size() > length.asInt()) points.removeFirst();
        });
        listen(Events.Render3D.class, e -> {
            var p = Mc.player();
            if (p == null || points.size() < 1) return;
            List<Vec3> list = new ArrayList<>(points);
            list.add(p.getPosition(e.partialTick()).add(0, 0.1, 0));
            for (int i = 1; i < list.size(); i++) {
                float t = i / (float) list.size();
                Gizmo3d.line(list.get(i - 1), list.get(i), Colors.fade(color.get(), 0.15f + 0.85f * t), width.asFloat(), false);
            }
        });
        listen(Events.WorldLeave.class, e -> points.clear());
    }

    @Override protected void onDisable() { points.clear(); }
}
