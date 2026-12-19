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
    /** Tells modules that a world frame starts; they queue what they want drawn (see Gizmo3d). */
    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void lumen$render3d(com.mojang.blaze3d.resource.GraphicsResourceAllocator allocator, net.minecraft.client.DeltaTracker delta, boolean outline,
                                net.minecraft.client.Camera camera, org.joml.Matrix4f m1, org.joml.Matrix4f m2, org.joml.Matrix4f m3,
                                com.mojang.blaze3d.buffers.GpuBufferSlice fog, org.joml.Vector4f fogColor, boolean sky, CallbackInfo ci) {
        pl.lumen.client.util.Gizmo3d.beginFrame();
        if (Lumen.bus() == null || !Mc.inWorld()) return;
        pl.lumen.client.util.Gizmo3d.captureProjection(m1, m2, m3);
        Lumen.bus().post(new Events.Render3D(Mc.mc().getDeltaTracker().getGameTimeDeltaPartialTick(false)));
    }
}
