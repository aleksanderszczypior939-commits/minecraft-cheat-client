package pl.lumen.client.gametest;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import pl.lumen.client.Lumen;
import pl.lumen.client.core.Module;
import pl.lumen.client.core.SafetyGate;
import pl.lumen.client.core.Setting;
import pl.lumen.client.event.Events;
import pl.lumen.client.util.Gizmo3d;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.concurrent.atomic.AtomicInteger;
import pl.lumen.client.gui.ClickGui;
import pl.lumen.client.hud.HudEditorScreen;
import pl.lumen.client.module.misc.CustomChat;
import pl.lumen.client.module.movement.FreeCam;
import pl.lumen.client.module.world.XRay;

/** Starts a real single-player world and exercises the client. Every result is written to the report. */
public class LumenGameTest implements FabricClientGameTest {
    private final List<String> report = new ArrayList<>();
    private int failures;
    private ClientGameTestContext c;
    private TestSingleplayerContext sp;

    private void check(String name, boolean ok, String detail) {
        if (!ok) failures++;
        report.add((ok ? "PASS " : "FAIL ") + name + (detail.isEmpty() ? "" : "  [" + detail + "]"));
    }

    private void note(String text) { report.add("NOTE " + text); }

    @Override
    public void runTest(ClientGameTestContext context) {
        c = context;
        try {
            run();
        } catch (Throwable t) {
            StringWriter sw = new StringWriter();
            t.printStackTrace(new PrintWriter(sw));
            check("test harness completed", false, sw.toString().replace('\n', ' ').substring(0, Math.min(1500, sw.toString().length())));
        }
        try {
            Files.write(Path.of("lumen-report.txt"), report);
        } catch (Exception e) {
            System.err.println("cannot write report: " + e);
        }
        report.forEach(l -> System.out.println("[LUMEN-TEST] " + l));
        if (failures > 0) throw new AssertionError(failures + " in-game checks failed, see lumen-report.txt");
    }

    // ------------------------------------------------------------ helpers

    private Module mod(String id) {
        Module m = Lumen.modules().byId(id);
        if (m == null) throw new IllegalStateException("no module " + id);
        return m;
    }

    private void on(String id) throws Exception { c.runOnClient(mc -> Lumen.modules().setEnabled(mod(id), true)); }
    private void off(String id) throws Exception { c.runOnClient(mc -> Lumen.modules().setEnabled(mod(id), false)); }
    private boolean running(String id) throws Exception { return c.computeOnClient(mc -> mod(id).enabled() && mod(id).active()); }
    private double x() throws Exception { return c.computeOnClient(mc -> mc.player.getX()); }
    private double y() throws Exception { return c.computeOnClient(mc -> mc.player.getY()); }
    private double z() throws Exception { return c.computeOnClient(mc -> mc.player.getZ()); }
    private float health() throws Exception { return c.computeOnClient(mc -> mc.player.getHealth()); }

    private void heal() {
        sp.getServer().runCommand("effect give @p minecraft:instant_health 1 10 true");
        sp.getServer().runCommand("effect give @p minecraft:saturation 5 10 true");
        c.waitTicks(3);
    }

    private void platform() throws Exception {
        sp.getServer().runCommand("tp @p 0 201 0");
        sp.getClientWorld().waitForChunksDownload();
        sp.getServer().runCommand("fill -20 200 -20 20 200 20 minecraft:stone");
        sp.getServer().runCommand("fill -20 201 -20 20 215 20 minecraft:air");
        sp.getServer().runCommand("tp @p 0 201 0 0 0");
        c.waitTicks(15);
    }

    /** Teleports the player up and waits until the fall is really over. */
    private void fallFrom(double height) throws Exception {
        sp.getServer().runCommand("tp @p 0 " + height + " 0");
        c.waitFor(mc -> mc.player != null && !mc.player.onGround(), 40);
        c.waitFor(mc -> mc.player != null && mc.player.onGround(), 400);
        c.waitTicks(3);
    }

    private Zombie zombie() throws Exception {
        return c.computeOnClient(mc -> {
            for (Entity e : mc.level.entitiesForRendering()) if (e instanceof Zombie z) return z;
            return null;
        });
    }

    // ------------------------------------------------------------ the test

    private void run() throws Exception {
        c.waitTicks(5);
        c.takeScreenshot("00-title");
        try (TestSingleplayerContext ctx = c.worldBuilder().create()) {
            sp = ctx;
            sp.getClientWorld().waitForChunksRender();
            sp.getServer().runCommand("time set midnight");
            c.waitTicks(10);
            platform();

            check("safety gate sees single-player", c.computeOnClient(mc -> Lumen.gate().state() == SafetyGate.State.SINGLEPLAYER), "");
            c.takeScreenshot("01-world");

            sweepEveryModule();
            menuKeys();
            chatGui();
            gizmoProbe();
            behaviours();
            guiPages();
            everythingAtOnce();
        }
    }

    private void sweepEveryModule() throws Exception {
        List<String> ids = c.computeOnClient(mc -> {
            List<String> l = new ArrayList<>();
            for (Module m : Lumen.modules().all()) if (!m.isAction()) l.add(m.id());
            return l;
        });
        note(ids.size() + " switchable modules in the sweep");
        for (String id : ids) {
            int warnings = c.computeOnClient(mc -> Lumen.log().size());
            boolean wasOn = c.computeOnClient(mc -> mod(id).enabled());
            if (!wasOn) on(id);
            c.waitTicks(8);
            boolean ok = running(id);
            int newWarnings = c.computeOnClient(mc -> Lumen.log().size()) - warnings;
            check("module " + id + " runs 8 ticks and frames without crashing", ok && newWarnings == 0, newWarnings == 0 ? "" : "warnings: " + c.computeOnClient(mc -> String.valueOf(Lumen.log())));
            if (!wasOn) off(id);
            sp.getServer().runCommand("tp @p 0 201 0 0 0");
            heal();
        }
        c.computeOnClient(mc -> { Lumen.log().clear(); return null; });
    }

    private void behaviours() throws Exception {
        platform();
        heal();

        // Sprint
        c.getInput().holdKey(o -> o.keyUp);
        on("sprint");
        c.waitTicks(12);
        check("Sprint makes the player sprint", c.computeOnClient(mc -> mc.player.isSprinting()), "");
        off("sprint");
        c.getInput().releaseKey(o -> o.keyUp);
        platform();

        // Speed
        double bx = x(), bz = z();
        c.getInput().holdKey(o -> o.keyUp);
        c.waitTicks(20);
        c.getInput().releaseKey(o -> o.keyUp);
        double base = Math.hypot(x() - bx, z() - bz);
        platform();
        on("speed");
        bx = x(); bz = z();
        c.getInput().holdKey(o -> o.keyUp);
        c.waitTicks(20);
        c.getInput().releaseKey(o -> o.keyUp);
        double fast = Math.hypot(x() - bx, z() - bz);
        off("speed");
        check("Speed moves the player farther in 20 ticks", fast > base * 1.15, String.format("without %.2f blocks, with %.2f blocks", base, fast));
        platform();

        // Reach and Step change real attributes
        on("reach");
        on("step");
        c.waitTicks(6);
        double reach = c.computeOnClient(mc -> mc.player.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE));
        double step = c.computeOnClient(mc -> mc.player.getAttributeValue(Attributes.STEP_HEIGHT));
        check("Reach raises the entity interaction range above 3", reach > 3.05, "range " + reach);
        check("Step raises the step height above 0.6", step > 0.7, "step " + step);
        off("reach");
        off("step");
        c.waitTicks(4);
        check("Reach and Step restore the vanilla values", c.computeOnClient(mc -> mc.player.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE) < 3.05
                && mc.player.getAttributeValue(Attributes.STEP_HEIGHT) < 0.7), "");

        // Fullbright
        on("fullbright");
        c.waitTicks(3);
        check("Fullbright raises the brightness setting", c.computeOnClient(mc -> mc.options.gamma().get() >= 2.0), "");
        off("fullbright");
        c.waitTicks(3);
        check("Fullbright restores the brightness setting", c.computeOnClient(mc -> mc.options.gamma().get() <= 1.0), "");

        // Fall damage control, then NoFall
        heal();
        fallFrom(212);
        float afterControl = health();
        check("control: falling without NoFall hurts", afterControl < 20f, "health " + afterControl);
        heal();
        on("nofall");
        fallFrom(240);
        float afterNoFall = health();
        check("NoFall prevents most of a 39 block fall (it would be lethal)", afterNoFall >= 15f, "health " + afterNoFall);
        off("nofall");
        platform();
        heal();

        // Fly
        sp.getServer().runCommand("tp @p 0 208 0");
        on("fly");
        c.waitTicks(30);
        double flyY = y();
        check("Fly keeps the player in the air", flyY > 206.5, "y " + flyY);
        off("fly");
        c.waitFor(mc -> mc.player != null && mc.player.onGround(), 200);
        heal();
        platform();

        // KillAura on a real zombie
        sp.getServer().runCommand("summon minecraft:zombie 0 201 3 {NoAI:1b,Silent:1b,PersistenceRequired:1b}");
        c.waitTicks(10);
        check("test zombie exists", zombie() != null, "");
        on("killaura");
        int waited = c.waitFor(mc -> {
            for (Entity e : mc.level.entitiesForRendering()) if (e instanceof Zombie z) return z.getHealth() < 20f || !z.isAlive();
            return true;
        }, 200);
        check("KillAura attacks a zombie within range", waited >= 0, "");
        Zombie z = zombie();
        check("zombie lost health or died", z == null || z.getHealth() < 20f || !z.isAlive(), z == null ? "gone" : "health " + z.getHealth());
        off("killaura");
        sp.getServer().runCommand("kill @e[type=minecraft:zombie]");
        c.waitTicks(5);
        platform();

        // Chat commands
        boolean handled = c.computeOnClient(mc -> CustomChat.handleCommand(".toggle sprint"));
        check("chat command .toggle is handled", handled, "");
        check("chat command toggled Sprint on", running("sprint"), "");
        c.computeOnClient(mc -> CustomChat.handleCommand(".toggle sprint"));
        check("a normal chat message is not swallowed", !c.computeOnClient(mc -> CustomChat.handleCommand("hello")), "");

        // Notifications
        c.runOnClient(mc -> Lumen.modules().setEnabled(mod("sprint"), true));
        check("toggling a module pushes a notification", c.computeOnClient(mc -> !Lumen.notifications().visible(Lumen.now()).isEmpty()), "");
        off("sprint");

        // FreeCam and XRay state
        on("freecam");
        c.waitTicks(5);
        check("FreeCam activates the detached camera", c.computeOnClient(mc -> FreeCam.cameraActive()), "");
        c.takeScreenshot("02-freecam");
        off("freecam");
        check("FreeCam deactivates", !c.computeOnClient(mc -> FreeCam.cameraActive()), "");
        sp.getServer().runCommand("setblock 0 200 4 minecraft:diamond_ore");
        sp.getServer().runCommand("setblock 2 200 4 minecraft:iron_ore");
        sp.getServer().runCommand("tp @p 0 201 0 0 40");
        c.waitTicks(10);
        c.takeScreenshot("03-xray-off");
        on("xray");
        c.waitTicks(20);
        sp.getClientWorld().waitForChunksRender();
        c.waitTicks(40);
        check("X-Ray is rendering", c.computeOnClient(mc -> XRay.isRendering()), "");
        c.takeScreenshot("03-xray-on");
        off("xray");
        sp.getClientWorld().waitForChunksRender();
        c.waitTicks(20);
        sp.getServer().runCommand("setblock 0 200 4 minecraft:stone");
        sp.getServer().runCommand("setblock 2 200 4 minecraft:stone");

        // Config profiles
        Module aura = mod("killaura");
        Setting.Number range = (Setting.Number) aura.setting("Range");
        c.runOnClient(mc -> range.set(4.5));
        boolean created = c.computeOnClient(mc -> Lumen.config().createProfile("gametest"));
        c.runOnClient(mc -> range.set(2.0));
        boolean back = c.computeOnClient(mc -> Lumen.config().switchProfile("default"));
        check("profile create and switch work", created && back, "");
        check("switching profile restores the saved setting", c.computeOnClient(mc -> Math.abs(range.get() - 4.5) < 0.01), "range " + range.get());
        c.computeOnClient(mc -> Lumen.config().switchProfile("gametest"));
        check("the other profile keeps its own value", c.computeOnClient(mc -> Math.abs(range.get() - 2.0) < 0.01), "range " + range.get());
        c.computeOnClient(mc -> Lumen.config().switchProfile("default"));
        check("profile can be deleted", c.computeOnClient(mc -> Lumen.config().deleteProfile("gametest")), "");
        c.runOnClient(mc -> range.reset());
    }

    private void gizmoProbe() throws Exception {
        platform();
        AtomicInteger frames = new AtomicInteger();
        var sub = c.computeOnClient(mc -> Lumen.bus().subscribe(Events.Render3D.class, e -> {
            frames.incrementAndGet();
            var p = mc.player;
            Gizmo3d.box(new AABB(p.getX() + 2, p.getY(), p.getZ() + 3, p.getX() + 3, p.getY() + 2, p.getZ() + 4), 0xFFFF2020, 3f, 0x60FF2020, false);
            Gizmo3d.line(p.position().add(0, 1, 0), p.position().add(5, 1, 5), 0xFF20FF20, 4f, true);
            Gizmo3d.text("LUMEN", p.position().add(-2, 2, 4), 0xFFFFFFFF, 1f, true);
        }));
        sp.getServer().runCommand("tp @p 0 201 0 0 10");
        c.waitTicks(15);
        check("Render3D event fires every frame", frames.get() > 5, "frames " + frames.get());
        c.takeScreenshot("06-gizmo-probe");
        // Does vanilla draw its own gizmos here? F3+G shows chunk borders.
        c.getInput().holdKey(292);
        c.getInput().pressKey(71);
        c.getInput().releaseKey(292);
        c.waitTicks(15);
        c.takeScreenshot("06-vanilla-chunk-borders");
        c.getInput().holdKey(292);
        c.getInput().pressKey(71);
        c.getInput().releaseKey(292);
        c.waitTicks(5);
        c.runOnClient(mc -> sub.close());
    }

    private void menuKeys() throws Exception {
        for (int key : new int[] {344, 290, 260}) {
            c.runOnClient(mc -> { mc.setScreen(null); Lumen.config().setMenuKey(key); });
            c.waitTicks(3);
            c.getInput().pressKey(key);
            c.waitTicks(5);
            check("menu key " + key + " opens the menu", c.computeOnClient(mc -> mc.screen instanceof pl.lumen.client.gui.ClickGui), c.computeOnClient(mc -> String.valueOf(mc.screen)));
            c.runOnClient(mc -> mc.setScreen(null));
            c.waitTicks(3);
        }
        // a module key
        c.runOnClient(mc -> mod("sprint").setKey(295));
        c.getInput().pressKey(295);
        c.waitTicks(3);
        check("a module keybind (F6) toggles its module", running("sprint"), "");
        c.getInput().pressKey(295);
        c.waitTicks(3);
        check("pressing it again switches it off", !running("sprint"), "");
        c.runOnClient(mc -> { mod("sprint").setKey(-1); Lumen.config().setMenuKey(344); });
    }

    private void chatGui() throws Exception {
        c.getInput().pressKey(84); // T opens the chat
        c.waitTicks(5);
        c.getInput().typeChars(".gui");
        c.getInput().pressKey(257); // Enter
        c.waitTicks(10);
        check("typing .gui in the real chat opens the menu", c.computeOnClient(mc -> mc.screen instanceof ClickGui), c.computeOnClient(mc -> String.valueOf(mc.screen)));
        c.takeScreenshot("07-gui-from-chat");
        c.runOnClient(mc -> mc.setScreen(null));
        c.waitTicks(3);
    }

    private void guiPages() throws Exception {
        platform();
        sp.getServer().runCommand("summon minecraft:zombie 0 201 4 {NoAI:1b,Silent:1b,PersistenceRequired:1b}");
        sp.getServer().runCommand("summon minecraft:cow 3 201 4 {NoAI:1b,Silent:1b,PersistenceRequired:1b}");
        sp.getServer().runCommand("setblock -3 201 4 minecraft:chest");
        sp.getServer().runCommand("summon minecraft:item 2 201 2 {Item:{id:\"minecraft:diamond\",count:3}}");
        c.waitTicks(10);
        sp.getServer().runCommand("tp @p 0 201 0 0 10");
        c.waitTicks(5);
        for (String id : List.of("esp", "playeresp", "entityesp", "itemesp", "tracers", "nametags", "storageesp", "chams", "hitbox", "blockoverlay")) {
            on(id);
            c.waitTicks(12);
            c.takeScreenshot("05-visual-" + id);
            off(id);
        }
        for (String id : List.of("esp", "playeresp", "entityesp", "itemesp", "tracers", "nametags", "storageesp", "chams", "hitbox", "blockoverlay", "targethud",
                "coordshud", "armorhud", "potionhud", "fpshud", "modulelist", "watermark", "sessionstats", "worldinfo", "minimap", "crosshair")) {
            if (Lumen.modules().byId(id) != null) on(id);
        }
        c.waitTicks(20);
        c.takeScreenshot("04-visuals-and-hud");
        for (String id : List.of("esp", "playeresp", "entityesp", "itemesp", "tracers", "nametags", "storageesp", "chams", "hitbox", "blockoverlay", "targethud",
                "coordshud", "armorhud", "potionhud", "fpshud", "modulelist", "watermark", "sessionstats", "worldinfo", "minimap", "crosshair")) {
            if (Lumen.modules().byId(id) != null) off(id);
        }
        sp.getServer().runCommand("kill @e[type=!minecraft:player]");

        for (int page = 0; page <= 10; page++) {
            final int p = page;
            c.runOnClient(mc -> ClickGui.open(p));
            c.waitTicks(25);
            check("ClickGui page " + page + " is open", c.computeOnClient(mc -> mc.screen instanceof ClickGui), "");
            c.takeScreenshot(String.format("10-gui-page-%02d", page));
        }
        c.runOnClient(mc -> mc.setScreen(new HudEditorScreen(null)));
        c.waitTicks(20);
        check("HUD editor opens", c.computeOnClient(mc -> mc.screen instanceof HudEditorScreen), "");
        check("HUD editor drew every preview without a module crashing", c.computeOnClient(mc -> Lumen.log().isEmpty()), c.computeOnClient(mc -> String.valueOf(Lumen.log())));
        c.takeScreenshot("11-hud-editor");
        c.runOnClient(mc -> mc.setScreen(null));
        c.waitTicks(3);
    }

    private void everythingAtOnce() throws Exception {
        platform();
        c.runOnClient(mc -> {
            for (Module m : Lumen.modules().all()) if (!m.isAction()) Lumen.modules().setEnabled(m, true);
        });
        c.waitTicks(60);
        List<String> dead = c.computeOnClient(mc -> {
            List<String> l = new ArrayList<>();
            for (Module m : Lumen.modules().all()) if (!m.isAction() && !(m.enabled() && m.active())) l.add(m.id());
            return l;
        });
        check("all modules enabled together survive 60 ticks", dead.isEmpty(), dead.toString());
        c.takeScreenshot("20-everything-on");
        c.runOnClient(mc -> {
            for (Module m : Lumen.modules().all()) if (!m.isAction()) Lumen.modules().setEnabled(m, false);
        });
        c.waitTicks(10);
    }
}
