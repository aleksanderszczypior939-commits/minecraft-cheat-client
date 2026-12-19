package pl.lumen.client.mixin;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(MultiPlayerGameMode.class)
public interface MultiPlayerGameModeAccessor {
    @Accessor("destroyDelay") void lumen$setDestroyDelay(int value);
    @Accessor("destroyProgress") float lumen$getDestroyProgress();
    @Accessor("destroyProgress") void lumen$setDestroyProgress(float value);
}
