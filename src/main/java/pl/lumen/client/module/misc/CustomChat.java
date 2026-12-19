package pl.lumen.client.module.misc;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import pl.lumen.client.Lumen;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.gui.ClickGui;
import pl.lumen.client.util.Mc;

/** Chat timestamps, friend highlighting and typed client commands (".help"). */
public final class CustomChat extends Module {
    private static CustomChat instance;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final Setting.Bool timestamps = add(new Setting.Bool("Timestamps", "Prefix messages with the time", true));
    private final Setting.Bool friends = add(new Setting.Bool("Highlight friends", "Mark messages that mention a friend", true));
    private final Setting.Bool commands = add(new Setting.Bool("Commands", "Handle messages that start with the prefix as client commands", true));
    private final Setting.Text prefix = add(new Setting.Text("Prefix", "Start of a client command", ".", 2));

    public CustomChat() {
        super("customchat", "Custom Chat", "Timestamps, friend highlighting and client commands such as .help.", Category.MISC, false);
        instance = this;
    }

    @Override public boolean enabledByDefault() { return true; }

    public static Component decorate(Component message) {
        CustomChat self = instance;
        if (self == null || !self.active()) return message;
        try {
            String plain = message.getString();
            Component out = message;
            if (self.friends.get()) {
                for (String f : Lumen.friends().all()) {
                    if (plain.toLowerCase(Locale.ROOT).contains(f.toLowerCase(Locale.ROOT))) {
                        out = Component.literal("§a★ §r").append(out);
                        break;
                    }
                }
            }
            if (self.timestamps.get()) out = Component.literal("§8[" + LocalTime.now().format(TIME) + "] §r").append(out);
            return out;
        } catch (RuntimeException e) {
            return message;
        }
    }

    /** @return true if the message was a client command and must not be sent to the server. */
    public static boolean handleCommand(String message) {
        CustomChat self = instance;
        if (self == null || !self.active() || !self.commands.get()) return false;
        String p = self.prefix.get();
        if (p.isEmpty() || !message.startsWith(p)) return false;
        String[] a = message.substring(p.length()).trim().split("\\s+");
        if (a.length == 0 || a[0].isEmpty()) return false;
        try {
            run(a);
        } catch (RuntimeException e) {
            Mc.say("§cCommand failed: " + e.getMessage());
        }
        return true;
    }

    private static Module find(String name) {
        String n = name.toLowerCase(Locale.ROOT).replace(" ", "");
        for (Module m : Lumen.modules().all()) {
            if (m.id().equals(n) || m.name().toLowerCase(Locale.ROOT).replace(" ", "").equals(n)) return m;
        }
        return null;
    }

    static int parseKey(String s) {
        String k = s.toUpperCase(Locale.ROOT);
        if (k.equals("NONE")) return Keys.NONE;
        if (k.length() == 1 && Character.isLetterOrDigit(k.charAt(0)) && k.charAt(0) < 128) return k.charAt(0); // GLFW codes equal ASCII
        if (k.matches("F([1-9]|1[0-2])")) return 290 + Integer.parseInt(k.substring(1)) - 1;
        return switch (k) {
            case "RSHIFT" -> 344; case "LSHIFT" -> 340; case "RCTRL" -> 345; case "LCTRL" -> 341;
            case "RALT" -> 346; case "LALT" -> 342; case "SPACE" -> 32; case "TAB" -> 258;
            case "UP" -> 265; case "DOWN" -> 264; case "LEFT" -> 263; case "RIGHT" -> 262;
            case "INSERT" -> 260; case "DELETE" -> 261; case "HOME" -> 268; case "END" -> 269;
            default -> -2;
        };
    }

    private static void run(String[] a) {
        String cmd = a[0].toLowerCase(Locale.ROOT);
        switch (cmd) {
            case "help" -> {
                Mc.say("§bCommands: §f.toggle <module>, .friend add|remove|list <name>, .config list|save|load <name>|new <name>,");
                Mc.say("§f.bind <module> <key|none>, .authorize <private address>, .clear");
            }
            case "toggle" -> {
                Module m = a.length > 1 ? find(a[1]) : null;
                if (m == null) { Mc.say("Unknown module. Use the name without spaces, e.g. .toggle killaura"); return; }
                if (m.isAction()) { Lumen.later(() -> Lumen.modules().toggle(m)); return; }
                boolean ok = Lumen.modules().toggle(m);
                if (ok) Mc.say(m.name() + (m.isAction() ? " opened" : m.enabled() ? " enabled" : " disabled"));
            }
            case "friend" -> {
                String sub = a.length > 1 ? a[1].toLowerCase(Locale.ROOT) : "list";
                switch (sub) {
                    case "add" -> Mc.say(a.length > 2 && Lumen.friends().add(a[2]) ? "Added " + a[2] : "Could not add (invalid or already a friend)");
                    case "remove" -> Mc.say(a.length > 2 && Lumen.friends().remove(a[2]) ? "Removed " + a[2] : "Not on the list");
                    default -> Mc.say("Friends: " + (Lumen.friends().all().isEmpty() ? "none" : String.join(", ", Lumen.friends().all())));
                }
            }
            case "config" -> {
                ConfigManager c = Lumen.config();
                String sub = a.length > 1 ? a[1].toLowerCase(Locale.ROOT) : "list";
                switch (sub) {
                    case "save" -> { c.save(); Mc.say("Saved profile " + c.activeProfile()); }
                    case "load" -> Mc.say(a.length > 2 && c.switchProfile(a[2]) ? "Loaded " + a[2] : "No such profile");
                    case "new" -> Mc.say(a.length > 2 && c.createProfile(a[2]) ? "Created " + a[2] : "Invalid or existing profile name");
                    default -> Mc.say("Profiles: " + String.join(", ", c.profiles()) + " (active: " + c.activeProfile() + ")");
                }
            }
            case "bind" -> {
                Module m = a.length > 1 ? find(a[1]) : null;
                int key = a.length > 2 ? parseKey(a[2]) : -2;
                if (m == null || key == -2) { Mc.say("Usage: .bind <module> <letter|digit|F1-F12|rshift|space|none>"); return; }
                m.setKey(key);
                Mc.say(m.name() + (key == Keys.NONE ? " unbound" : " bound to " + a[2].toUpperCase(Locale.ROOT)));
            }
            case "authorize" -> {
                if (a.length < 2) { Mc.say("Usage: .authorize <address of your private test server>"); return; }
                Lumen.gate().authorize(a[1]);
                Lumen.config().markDirty();
                if (Mc.level() != null) Lumen.newWorldState(Mc.mc());
                Mc.say("Authorized " + a[1] + " (only private-network addresses ever work)");
            }
            case "clear" -> Mc.mc().gui.getChat().clearMessages(false);
            case "gui" -> Lumen.later(ClickGui::open);
            default -> Mc.say("Unknown command. Try .help");
        }
    }
}
