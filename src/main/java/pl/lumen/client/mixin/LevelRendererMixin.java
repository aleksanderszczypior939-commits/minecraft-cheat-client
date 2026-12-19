package pl.lumen.client.mixin;

import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.lumen.client.Lumen;
import pl.lumen.client.event.Events;
import pl.lumen.client.util.Mc;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
    /**
     * Gizmos are collected for the whole frame and turned into draw calls when the frame graph runs,
     * so they have to be submitted here, before the graph is built.
     */
    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void lumen$render3d(CallbackInfo ci) {
        pl.lumen.client.util.Gizmo3d.beginFrame();
        if (Lumen.bus() == null || !Mc.inWorld()) return;
        Lumen.bus().post(new Events.Render3D(Mc.mc().getDeltaTracker().getGameTimeDeltaPartialTick(false)));
    }
}
