package pl.lumen.client.mixin;

import net.minecraft.client.OptionInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(OptionInstance.class)
public interface OptionInstanceAccessor<T> {
    /** Writes the value without the range validation of {@code set}. */
    @Accessor("value") void lumen$setRawValue(T value);
}
