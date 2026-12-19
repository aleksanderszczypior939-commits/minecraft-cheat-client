package pl.lumen.client.mixin;

import net.minecraft.client.Camera;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.lumen.client.module.movement.FreeCam;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow private boolean detached;
    @Shadow protected abstract void setPosition(Vec3 position);
    @Shadow protected abstract void setRotation(float yaw, float pitch);

    @Inject(method = "setup", at = @At("TAIL"))
    private void lumen$freecam(Level level, Entity entity, boolean detached, boolean mirrored, float partial, CallbackInfo ci) {
        if (FreeCam.cameraActive()) {
            detached = true;
            setPosition(FreeCam.position(partial));
            setRotation(FreeCam.yaw(), FreeCam.pitch());
        }
    }
}
