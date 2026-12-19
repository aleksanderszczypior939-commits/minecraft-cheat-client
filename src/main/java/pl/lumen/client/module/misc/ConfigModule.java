package pl.lumen.client.module.misc;

import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.gui.ClickGui;

public final class ConfigModule extends Module {
    public ConfigModule() {
        super("configmanager", "Configuration Manager", "Opens the profile page: create, switch, delete and reset profiles.", Category.MISC, false);
    }
    @Override public boolean isAction() { return true; }
    @Override public void run() { ClickGui.open(ClickGui.PAGE_PROFILES); }
}
