package pl.lumen.client.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Minecraft.class)
public interface MinecraftAccessor {
    @Invoker("startAttack") boolean lumen$startAttack();
    @Invoker("startUseItem") void lumen$startUseItem();
    @Accessor("rightClickDelay") void lumen$setRightClickDelay(int value);
}
