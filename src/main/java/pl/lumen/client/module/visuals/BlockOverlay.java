package pl.lumen.client.module.visuals;

import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import pl.lumen.client.Lumen;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.util.*;

public final class BlockOverlay extends Module {
    private final Setting.Color outline = add(new Setting.Color("Outline", "", 0xFF7C5CFF));
    private final Setting.Color fill = add(new Setting.Color("Fill", "", 0x407C5CFF));
    private final Setting.Number width = add(new Setting.Number("Line width", "", 2.5, 1.0, 6.0, 0.5));
    private final Setting.Bool pulse = add(new Setting.Bool("Pulse", "Slowly pulse the fill", true));

    public BlockOverlay() {
        super("blockoverlay", "Block Overlay", "Highlights the block you are looking at.", Category.VISUALS, false);
    }

    @Override protected void onEnable() {
        listen(Events.Render3D.class, e -> {
            var mc = Mc.mc();
            if (mc.level == null || !(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
            var pos = hit.getBlockPos();
            var shape = mc.level.getBlockState(pos).getShape(mc.level, pos);
            if (shape.isEmpty()) return;
            var box = shape.bounds().move(pos).inflate(0.003);
            int f = fill.get();
            if (pulse.get()) f = Colors.fade(f, 0.65f + 0.35f * (float) Math.sin(Lumen.now() / 350.0));
            Gizmo3d.box(box, outline.get(), width.asFloat(), f, false);
        });
    }
}
