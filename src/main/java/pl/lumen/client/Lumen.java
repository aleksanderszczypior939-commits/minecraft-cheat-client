package pl.lumen.client;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.event.Events;
import pl.lumen.client.hud.HudModule;
import pl.lumen.client.module.combat.*;
import pl.lumen.client.module.misc.*;
import pl.lumen.client.module.movement.*;
import pl.lumen.client.module.player.*;
import pl.lumen.client.module.visuals.*;
import pl.lumen.client.module.world.*;
import pl.lumen.client.util.Mc;

/** Central access point to the client's services. */
public final class Lumen {
    public static final String NAME = "Lumen";
    public static final String TARGET_MINECRAFT = "1.21.11";

    private static EventBus bus;
    private static SafetyGate gate;
    private static ModuleManager modules;
    private static ConfigManager config;
    private static final Friends FRIENDS = new Friends();
    private static final Waypoints WAYPOINTS = new Waypoints();
    private static final Notifications NOTIFICATIONS = new Notifications();
    private static Trackers.Session session;
    private static final List<String> LOG = new ArrayList<>();
    private static int lastKey = Keys.NONE;

    private static final java.util.ArrayDeque<Runnable> LATER = new java.util.ArrayDeque<>();

    /** Runs the task at the start of the next client tick (the chat screen closes itself after a command, which would close a screen opened now). */
    public static void later(Runnable task) { LATER.add(task); }

    public static void runLater() {
        Runnable r;
        while ((r = LATER.poll()) != null) {
            try { r.run(); } catch (RuntimeException e) { warn("Deferred task failed: " + e); }
        }
    }

    private Lumen() {}

    public static EventBus bus() { return bus; }
    public static SafetyGate gate() { return gate; }
    public static ModuleManager modules() { return modules; }
    public static ConfigManager config() { return config; }
    public static Friends friends() { return FRIENDS; }
    public static Waypoints waypoints() { return WAYPOINTS; }
    public static Notifications notifications() { return NOTIFICATIONS; }
    public static Trackers.Session session() { return session; }
    public static void newSession() { session = new Trackers.Session(System.currentTimeMillis()); }
    public static List<String> log() { return LOG; }
    public static long now() { return System.currentTimeMillis(); }

    public static void warn(String message) {
        LOG.add(message);
        System.err.println("[Lumen] " + message);
    }

    public static List<HudModule> hudModules() {
        List<HudModule> list = new ArrayList<>();
        for (Module m : modules.all()) if (m instanceof HudModule h) list.add(h);
        return list;
    }

    /** Creates every service and registers every module. Called once at startup. */
    public static void init() {
        bus = new EventBus((event, error) -> warn("Listener for " + event.getClass().getSimpleName() + " failed: " + error));
        gate = new SafetyGate();
        modules = new ModuleManager(bus, gate);
        newSession();
        registerModules();
        Path dir = FabricLoader.getInstance().getConfigDir().resolve("lumen");
        config = new ConfigManager(dir, modules, FRIENDS, WAYPOINTS, Lumen::warn);
        FRIENDS.onChange(config::markDirty);
        WAYPOINTS.onChange(config::markDirty);
        modules.setListener(new ModuleManager.Listener() {
            @Override public void toggled(Module m, boolean enabled) {
                ModuleNotifications.toggled(m, enabled);
            }
            @Override public void blocked(Module m) {
                NOTIFICATIONS.push(m.name(), "Restricted: works only in single-player or authorized private servers", Notifications.Kind.WARNING, now(), 4000);
            }
            @Override public void failed(Module m, Throwable e) {
                warn("Module " + m.name() + " crashed and was switched off: " + e);
                NOTIFICATIONS.push(m.name(), "Crashed and was switched off", Notifications.Kind.ERROR, now(), 5000);
            }
            @Override public void changed() { config.markDirty(); }
        });
        config.loadAll();
    }

    private static void registerModules() {
        ModuleManager m = modules;
        // Combat
        m.register(new KillAura());
        m.register(new AimAssist());
        m.register(new AutoClicker());
        m.register(new TriggerBot());
        m.register(new Reach());
        m.register(new Criticals());
        m.register(new Velocity());
        m.register(new AntiKnockback());
        m.register(new HitboxVisualizer());
        m.register(new TargetHud());
        m.register(new ComboCounter());
        // Movement
        m.register(new FreeCam());
        m.register(new Fly());
        m.register(new Speed());
        m.register(new Sprint());
        m.register(new Step());
        m.register(new NoFall());
        m.register(new Spider());
        m.register(new SafeWalk());
        m.register(new AutoJump());
        m.register(new ElytraHelper());
        // Player
        m.register(new AutoTool());
        m.register(new FastPlace());
        m.register(new FastBreak());
        m.register(new InventoryManager());
        m.register(new AutoEat());
        m.register(new ChestStealer());
        m.register(new AutoRespawn());
        m.register(new Fullbright());
        m.register(new AntiAfk());
        // Visuals
        m.register(new Esp());
        m.register(new PlayerEsp());
        m.register(new EntityEsp());
        m.register(new ItemEsp());
        m.register(new Tracers());
        m.register(new Nametags());
        m.register(new StorageEsp());
        m.register(new Chams());
        m.register(new Breadcrumbs());
        m.register(new WaypointsModule());
        m.register(new BlockOverlay());
        m.register(new EntityIndicators());
        m.register(new CustomCrosshair());
        m.register(new PotionEffectsHud());
        m.register(new ArmorHud());
        m.register(new CoordinatesHud());
        m.register(new FpsPingHud());
        m.register(new ModuleList());
        m.register(new Watermark());
        // World
        m.register(new XRay());
        m.register(new CaveFinder());
        m.register(new BlockFinder());
        m.register(new DamageIndicator());
        m.register(new WorldInfoHud());
        m.register(new Minimap());
        m.register(new ChunkBorders());
        // Misc
        m.register(new ClientNotifications());
        m.register(new ModuleNotifications());
        m.register(new DiscordPresence());
        m.register(new CustomChat());
        m.register(new ConfigModule());
        m.register(new FriendModule());
        m.register(new KeybindModule());
        m.register(new SessionStatsHud());
    }

    // ---- hooks called by LumenClient and mixins

    public static void onKey(int key, int action) {
        if (modules == null) return;
        Minecraft mc = Mc.mc();
        bus.post(new Events.Key(key, action));
        if (action == 2) return; // key repeat
        boolean pressed = action == 1;
        if (mc.screen != null) return;
        if (pressed && key == config.menuKey()) {
            later(pl.lumen.client.gui.ClickGui::open);
            return;
        }
        for (Module module : modules.all()) {
            if (module.key() != key || key == Keys.NONE) continue;
            if (module.isAction()) {
                if (pressed) modules.setEnabled(module, true);
            } else if (module.holdToActivate()) {
                modules.setEnabled(module, pressed);
            } else if (pressed) {
                modules.toggle(module);
            }
        }
    }

    /** Works out which gate state applies to the world we just joined. */
    public static void onJoin(Minecraft mc) {
        newWorldState(mc);
        bus.post(new Events.WorldJoin());
    }

    public static void newWorldState(Minecraft mc) {
        if (mc.hasSingleplayerServer()) {
            gate.enterSingleplayer();
        } else {
            ServerData data = mc.getCurrentServer();
            String typed = data == null ? "" : data.ip;
            InetAddress remote = null;
            var connection = mc.getConnection();
            if (connection != null) {
                SocketAddress address = connection.getConnection().getRemoteAddress();
                if (address instanceof InetSocketAddress inet) remote = inet.getAddress();
            }
            gate.enterServer(typed, remote);
        }
        modules.refresh();
        if (gate.state() == SafetyGate.State.BLOCKED) {
            NOTIFICATIONS.push("Restricted modules off", "This server is not a private test server", Notifications.Kind.INFO, now(), 5000);
        }
    }

    public static void onLeave() {
        gate.leaveWorld();
        modules.refresh();
        bus.post(new Events.WorldLeave());
    }
}
