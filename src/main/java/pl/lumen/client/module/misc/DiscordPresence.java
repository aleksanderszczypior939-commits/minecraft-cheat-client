package pl.lumen.client.module.misc;

import pl.lumen.client.Lumen;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.util.Mc;

/**
 * Discord Rich Presence over the local Discord IPC socket. Needs the id of a Discord application
 * the user created themselves (discord.com/developers); without it nothing is sent.
 */
public final class DiscordPresence extends Module {
    private final Setting.Text appId = add(new Setting.Text("Application ID", "Id of your own Discord application", "", 24));
    private final Setting.Bool showWorld = add(new Setting.Bool("Show mode", "Show Singleplayer or Multiplayer (never the server address)", true));

    private volatile boolean running;
    private volatile String details = "In menus";
    private volatile String status = "";
    private Thread thread;

    public DiscordPresence() {
        super("discordrpc", "Discord Rich Presence", "Shows your Minecraft activity on Discord. Needs your own Application ID.", Category.MISC, false);
    }

    @Override public String suffix() { return status; }

    @Override
    protected void onEnable() {
        String id = appId.get().trim();
        if (!id.matches("\\d{15,25}")) {
            status = "needs ID";
            return;
        }
        running = true;
        long start = System.currentTimeMillis() / 1000;
        listen(Events.Tick.class, e -> {
            if (!showWorld.get()) details = "Playing Minecraft";
            else details = Mc.mc().hasSingleplayerServer() ? "Singleplayer" : "Multiplayer";
        });
        thread = new Thread(() -> loop(id, start), "Lumen-Discord");
        thread.setDaemon(true);
        thread.start();
    }

    private void loop(String id, long start) {
        DiscordIpc ipc = null;
        try {
            while (running) {
                try {
                    if (ipc == null) {
                        ipc = DiscordIpc.connect(id);
                        status = "connected";
                    }
                    ipc.setActivity(details, "Lumen client", start);
                } catch (java.io.IOException e) {
                    if (ipc != null) ipc.close();
                    ipc = null;
                    status = "Discord not running";
                }
                Thread.sleep(15_000);
            }
        } catch (InterruptedException ignored) {
            // stopping
        } finally {
            if (ipc != null) ipc.close();
        }
    }

    @Override
    protected void onDisable() {
        running = false;
        if (thread != null) thread.interrupt();
        thread = null;
        status = "";
    }
}
