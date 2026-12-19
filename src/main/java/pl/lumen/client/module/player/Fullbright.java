package pl.lumen.client.module.player;

import net.minecraft.client.OptionInstance;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.mixin.OptionInstanceAccessor;
import pl.lumen.client.util.*;

public final class Fullbright extends Module {
    private static int users;
    private static double saved = 0.5;
    private final Setting.Number strength = add(new Setting.Number("Brightness", "Gamma value (vanilla maximum is 1)", 12, 2, 16, 1));

    public Fullbright() {
        super("fullbright", "Fullbright", "Makes everything fully lit.", Category.PLAYER, false);
    }

    /** Other modules (X-Ray) borrow the effect; the original brightness returns when the last user leaves. */
    @SuppressWarnings("unchecked")
    public static void acquire(double gamma) {
        var options = Mc.mc().options;
        if (options == null) return;
        OptionInstance<Double> g = options.gamma();
        if (users++ == 0) saved = g.get();
        ((OptionInstanceAccessor<Double>) (Object) g).lumen$setRawValue(gamma);
    }

    @SuppressWarnings("unchecked")
    public static void release() {
        var options = Mc.mc().options;
        if (options == null || users == 0) return;
        if (--users == 0) ((OptionInstanceAccessor<Double>) (Object) options.gamma()).lumen$setRawValue(saved);
    }

    @SuppressWarnings("unchecked")
    public static void keep(double gamma) {
        var options = Mc.mc().options;
        if (options != null && users > 0 && options.gamma().get() != gamma) ((OptionInstanceAccessor<Double>) (Object) options.gamma()).lumen$setRawValue(gamma);
    }

    @Override protected void onEnable() {
        acquire(strength.get());
        listen(Events.Tick.class, e -> keep(strength.get()));
    }

    @Override protected void onDisable() { release(); }
}
