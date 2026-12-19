package pl.lumen.client.module.misc;

import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.gui.ClickGui;

public final class KeybindModule extends Module {
    public KeybindModule() {
        super("keybindmanager", "Keybind Manager", "Opens the keybind overview of every module.", Category.MISC, false);
    }
    @Override public boolean isAction() { return true; }
    @Override public void run() { ClickGui.open(ClickGui.PAGE_BINDS); }
}
