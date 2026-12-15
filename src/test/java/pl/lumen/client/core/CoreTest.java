package pl.lumen.client.core;

import static org.junit.jupiter.api.Assertions.*;

import java.io.*;
import java.net.InetAddress;
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CoreTest {
    static final class Ping {}

    static final class Probe extends Module {
        final Setting.Number range = add(new Setting.Number("Range", "", 3.0, 1.0, 6.0, 0.1));
        final Setting.Color color = add(new Setting.Color("Color", "", 0xFF112233));
        final Setting.Mode mode = add(new Setting.Mode("Mode", "", "a", "a", "b"));
        int enables, disables, pings;
        Probe(String id, boolean restricted) { super(id, id, "probe module", Category.MISC, restricted); }
        @Override protected void onEnable() { enables++; listen(Ping.class, p -> pings++); }
        @Override protected void onDisable() { disables++; }
    }

    private static ModuleManager manager() {
        return new ModuleManager(new EventBus((e, t) -> fail(t)), new SafetyGate());
    }

    private static InetAddress ip(String s) throws Exception { return InetAddress.getByName(s); }

    @Test void listenersOnlyRunWhileEnabled() {
        ModuleManager m = manager();
        Probe p = m.register(new Probe("p", false));
        m.toggle(p);
        m.bus().post(new Ping());
        m.toggle(p);
        m.bus().post(new Ping());
        assertEquals(1, p.pings);
        assertEquals(1, p.enables);
        assertEquals(1, p.disables);
        assertEquals(0, m.bus().listenerCount(Ping.class));
    }

    @Test void oneFailingListenerDoesNotStopTheOthers() {
        AtomicInteger errors = new AtomicInteger(), calls = new AtomicInteger();
        EventBus bus = new EventBus((e, t) -> errors.incrementAndGet());
        bus.subscribe(Ping.class, p -> { throw new IllegalStateException("boom"); });
        bus.subscribe(Ping.class, p -> calls.incrementAndGet());
        bus.post(new Ping());
        assertEquals(1, errors.get());
        assertEquals(1, calls.get());
    }

    @Test void publicServersCanNeverRunRestrictedModules() throws Exception {
        SafetyGate g = new SafetyGate();
        g.authorize("play.example.net");
        g.enterServer("play.example.net", ip("93.184.216.34"));
        assertEquals(SafetyGate.State.BLOCKED, g.state());
        g.enterServer("192.168.1.20", ip("192.168.1.20"));
        assertEquals(SafetyGate.State.BLOCKED, g.state(), "private servers need authorization");
        g.authorize("192.168.1.20");
        g.enterServer("192.168.1.20", ip("192.168.1.20"));
        assertEquals(SafetyGate.State.TEST_SERVER, g.state());
        g.enterServer("localhost", ip("127.0.0.1"));
        assertEquals(SafetyGate.State.TEST_SERVER, g.state());
        g.enterServer("x", null);
        assertEquals(SafetyGate.State.BLOCKED, g.state());
    }

    @Test void gateSuspendsAndResumesRestrictedModules() throws Exception {
        ModuleManager m = manager();
        Probe p = m.register(new Probe("p", true));
        m.gate().enterSingleplayer();
        m.toggle(p);
        assertTrue(p.active());
        m.gate().enterServer("mc.example.com", ip("93.184.216.34"));
        m.refresh();
        assertTrue(p.enabled());
        assertFalse(p.active());
        m.setEnabled(p, false);
        assertFalse(m.setEnabled(p, true), "must refuse to enable on a public server");
        m.gate().leaveWorld();
        assertTrue(m.setEnabled(p, true));
        assertFalse(p.active());
        m.gate().enterSingleplayer();
        m.refresh();
        assertTrue(p.active());
    }

    @Test void numberSettingsSnapAndClamp() {
        Setting.Number n = new Setting.Number("n", "", 3, 1, 6, 0.5);
        n.set(100.0);
        assertEquals(6.0, n.get());
        n.set(2.3);
        assertEquals(2.5, n.get());
        n.set(Double.NaN);
        assertEquals(2.5, n.get());
    }

    @Test void configRoundTripAndProfiles(@TempDir Path dir) throws Exception {
        List<String> warnings = new ArrayList<>();
        ModuleManager m = manager();
        Probe p = m.register(new Probe("p", false));
        Friends friends = new Friends();
        Waypoints ways = new Waypoints();
        ConfigManager c = new ConfigManager(dir, m, friends, ways, warnings::add);
        c.loadAll();
        p.range.set(4.5);
        p.color.set(0x80FF0000);
        p.mode.set("b");
        p.setKey(82);
        m.toggle(p);
        friends.add("Steve");
        ways.add(new Waypoints.Waypoint("home", 1, 2, 3, "sp:w", "overworld", -1));
        m.gate().authorize("192.168.0.5");
        c.save();

        ModuleManager m2 = manager();
        Probe p2 = m2.register(new Probe("p", false));
        Friends friends2 = new Friends();
        Waypoints ways2 = new Waypoints();
        ConfigManager c2 = new ConfigManager(dir, m2, friends2, ways2, warnings::add);
        c2.loadAll();
        assertEquals(4.5, p2.range.get());
        assertEquals(0x80FF0000, p2.color.get());
        assertEquals("b", p2.mode.get());
        assertEquals(82, p2.key());
        assertTrue(p2.active());
        assertTrue(friends2.contains("steve"));
        assertEquals(1, ways2.all().size());
        assertTrue(m2.gate().authorized().contains("192.168.0.5"));

        assertTrue(c2.createProfile("pvp test"));
        p2.range.set(2.0);
        m2.toggle(p2);
        assertTrue(c2.switchProfile("default"));
        assertEquals(4.5, p2.range.get());
        assertTrue(p2.enabled());
        assertTrue(c2.switchProfile("pvp test"));
        assertEquals(2.0, p2.range.get());
        assertFalse(p2.enabled());
        assertFalse(c2.deleteProfile("pvp test"), "active profile cannot be deleted");
        assertFalse(c2.createProfile("../evil"));
        assertEquals(List.of("default", "pvp test"), c2.profiles());
        assertTrue(warnings.isEmpty(), warnings.toString());
    }

    @Test void brokenConfigIsBackedUp(@TempDir Path dir) throws Exception {
        Files.createDirectories(dir.resolve("profiles"));
        Files.writeString(dir.resolve("profiles/default.json"), "{ not json");
        List<String> warnings = new ArrayList<>();
        ModuleManager m = manager();
        Probe p = m.register(new Probe("p", false));
        new ConfigManager(dir, m, new Friends(), new Waypoints(), warnings::add).loadAll();
        assertEquals(3.0, p.range.get());
        assertEquals(1, warnings.size());
        assertTrue(Files.exists(dir.resolve("profiles/default.json.broken")));
    }

    @Test void mathHelpers() {
        float[] east = MathUtil.rotationTo(1, 0, 0);
        assertEquals(-90f, east[0], 0.001);
        assertEquals(0f, east[1], 0.001);
        assertEquals(-90f, MathUtil.rotationTo(0, 1, 0)[1], 0.001);
        assertEquals(181f, MathUtil.stepAngle(179f, -179f, 5f), 0.001);
        for (int color : new int[] {0xFF7C5CFF, 0x8035C2FF, 0xFF000000, 0xFFFFFFFF}) {
            float[] hsv = Colors.toHsv(color);
            assertEquals(color, Colors.fromHsv(hsv[0], hsv[1], hsv[2], Colors.alpha(color)));
        }
    }

    @Test void trackersAndHudLayout() {
        Trackers.Clicker clicker = new Trackers.Clicker(new Random(1));
        int clicks = 0;
        for (long t = 0; t < 10_000; t += 10) if (clicker.ready(t, 10, 10)) clicks++;
        assertEquals(100, clicks);
        Trackers.Combo combo = new Trackers.Combo();
        combo.hit(10_000, 3000);
        combo.hit(11_000, 3000);
        assertEquals(2, combo.count(12_000, 3000));
        assertEquals(0, combo.count(20_000, 3000));
        combo.damaged();
        assertEquals(2, combo.best());
        assertEquals(380, HudLayout.resolve(1.0, 480, 100));
        assertEquals(0, HudLayout.resolve(0.5, 50, 100));
        assertEquals("1:01:01", Trackers.Session.duration(3_661_000));
    }

    @Test void discordHandshakeAndActivity(@TempDir Path dir) throws Exception {
        Path socket = dir.resolve("ipc");
        List<String> received = Collections.synchronizedList(new ArrayList<>());
        try (ServerSocketChannel server = ServerSocketChannel.open(StandardProtocolFamily.UNIX)) {
            server.bind(UnixDomainSocketAddress.of(socket));
            Thread fake = new Thread(() -> {
                try (SocketChannel ch = server.accept()) {
                    DataInputStream in = new DataInputStream(Channels.newInputStream(ch));
                    for (int i = 0; i < 2; i++) {
                        in.readInt();
                        int len = Integer.reverseBytes(in.readInt());
                        received.add(new String(in.readNBytes(len)));
                        ByteBuffer reply = ByteBuffer.allocate(10).order(ByteOrder.LITTLE_ENDIAN);
                        reply.putInt(1).putInt(2).put("{}".getBytes()).flip();
                        ch.write(reply);
                    }
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            });
            fake.start();
            try (DiscordIpc ipc = DiscordIpc.open(socket, "123")) {
                ipc.setActivity("Playing", "Single-player", 1);
            }
            fake.join(5000);
        }
        assertTrue(received.get(0).contains("\"client_id\":\"123\""));
        assertTrue(received.get(1).contains("SET_ACTIVITY"));
    }
}
