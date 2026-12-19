package pl.lumen.client.module.misc;

import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.gui.ClickGui;

public final class FriendModule extends Module {
    public FriendModule() {
        super("friendsystem", "Friend System", "Opens the friend list. Friends are skipped by combat modules and tagged in chat.", Category.MISC, false);
    }
    @Override public boolean isAction() { return true; }
    @Override public void run() { ClickGui.open(ClickGui.PAGE_FRIENDS); }
}
