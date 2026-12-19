package pl.lumen.client.module.misc;

import pl.lumen.client.Lumen;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;

/** Pushes a toast whenever another module is switched on or off. */
public final class ModuleNotifications extends Module {
    private static ModuleNotifications instance;
    private final Setting.Number duration = add(new Setting.Number("Duration", "Seconds a toast stays visible", 2.0, 0.5, 8.0, 0.5));

    public ModuleNotifications() {
        super("modulenotifications", "Module Notifications", "Shows a toast when a module is toggled.", Category.MISC, false);
        instance = this;
    }

    @Override public boolean enabledByDefault() { return true; }

    public static void toggled(Module m, boolean enabled) {
        ModuleNotifications self = instance;
        if (self == null || !self.active() || m == self) return;
        if (Lumen.config() != null && Lumen.config().loading()) return;
        Lumen.notifications().push(m.name(), enabled ? "Enabled" : "Disabled",
                enabled ? Notifications.Kind.ON : Notifications.Kind.OFF, Lumen.now(), Math.round(self.duration.get() * 1000));
    }
}
