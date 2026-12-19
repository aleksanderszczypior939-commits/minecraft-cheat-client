package pl.lumen.client.gui;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import pl.lumen.client.Lumen;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.gfx.Draw;
import pl.lumen.client.gfx.Theme;
import pl.lumen.client.hud.HudEditorScreen;

/** The main menu: category navigation, module cards with settings, and the management pages. */
public final class ClickGui extends Screen {
    public static final int PAGE_PROFILES = 6, PAGE_FRIENDS = 7, PAGE_SAFETY = 8, PAGE_WAYPOINTS = 9, PAGE_BINDS = 10;
    private static final int W = 580, H = 384, SIDEBAR = 120, CONTENT_X = SIDEBAR + 12, CONTENT_W = W - CONTENT_X - 12;
    private static final int TOP = 52, CARD_H = 42;
    private static final String[] PAGE_NAMES = {"Combat", "Movement", "Player", "Visuals", "World", "Misc", "Profiles", "Friends", "Safety", "Waypoints", "Keybinds"};

    // state that survives closing and reopening the menu
    private static final Ui UI = new Ui();
    private static int page = 0;
    private static double centerX = Double.NaN, centerY = Double.NaN;
    private static final TextField SEARCH = new TextField("", 24);
    private static final float[] SCROLL = new float[16];
    private static final float[] SCROLL_TARGET = new float[16];
    private static final TextField PROFILE_NAME = new TextField("", 24);
    private static final TextField FRIEND_NAME = new TextField("", 16);
    private static final TextField SERVER_ADDR = new TextField("", 64);
    private static final TextField WAYPOINT_NAME = new TextField("", 24);

    private float openT;
    private float scale = 1f;
    private double originX, originY;
    private boolean windowDrag;
    private double dragOffX, dragOffY;
    private Object listening;
    private long last = System.nanoTime();
    private String status = "";
    private long statusUntil;

    private ClickGui() {
        super(Component.literal("Lumen"));
        PROFILE_NAME.allowed = cp -> Character.isLetterOrDigit(cp) || cp == ' ' || cp == '_' || cp == '-';
        FRIEND_NAME.allowed = cp -> cp < 128 && (Character.isLetterOrDigit(cp) || cp == '_');
        SERVER_ADDR.allowed = cp -> cp > 32 && cp < 127;
        PROFILE_NAME.onSubmit = this::createProfile;
        FRIEND_NAME.onSubmit = this::addFriend;
        SERVER_ADDR.onSubmit = this::authorize;
        WAYPOINT_NAME.onSubmit = this::addWaypoint;
    }

    public static void open() { Minecraft.getInstance().setScreen(new ClickGui()); }

    public static void open(int targetPage) {
        page = targetPage;
        open();
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        g.fill(0, 0, width, height, Colors.withAlpha(0x05060A, Math.round(150 * Math.min(1f, openT))));
    }

    // ------------------------------------------------------------------ frame

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - last) / 1e9f);
        last = now;
        openT = MathUtil.approach(openT, 1f, 14f, dt);
        renderBackground(g, mouseX, mouseY, partialTick);
        Config.save(Lumen.config());

        float fit = Math.min(1f, Math.min((width - 12f) / W, (height - 12f) / H));
        float e = MathUtil.easeOutCubic(openT);
        scale = fit * (0.93f + 0.07f * e);
        if (Double.isNaN(centerX)) { centerX = width / 2.0; centerY = height / 2.0; }
        double halfW = W * fit / 2, halfH = H * fit / 2;
        centerX = MathUtil.clamp(centerX, Math.min(halfW, width - halfW) - halfW + 40, Math.max(halfW, width - halfW) + halfW - 40);
        centerY = MathUtil.clamp(centerY, 40, height - 40);
        originX = centerX - W * scale / 2;
        originY = centerY - H * scale / 2;
        int lx = (int) Math.floor((mouseX - originX) / scale), ly = (int) Math.floor((mouseY - originY) / scale);

        Draw d = new Draw(g);
        d.alpha = e;
        UI.begin(d, lx, ly, dt);
        g.pose().pushMatrix();
        g.pose().translate((float) originX, (float) originY);
        g.pose().scale(scale, scale);
        drawWindow(d, dt);
        g.pose().popMatrix();
        d.alpha = 1f;
    }

    private void drawWindow(Draw d, float dt) {
        d.shadow(0, 0, W, H, 12, 14, Theme.SHADOW);
        d.round(0, 0, W, H, 12, Theme.BG);
        d.border(0, 0, W, H, 12, Theme.BORDER);
        // sidebar with rounded left corners only
        UI.clip(0, 0, SIDEBAR, H);
        d.round(0, 0, SIDEBAR + 14, H, 12, Theme.SIDEBAR);
        UI.unclip();
        d.rect(SIDEBAR, 8, 1, H - 16, Theme.BORDER);

        UI.hit(0, 0, W, 44, b -> { if (b != 0) return false; windowDrag = true; return true; });

        drawSidebar(d);
        drawHeader(d);
        UI.clip(CONTENT_X - 4, TOP - 2, CONTENT_W + 8, H - TOP - 6);
        int visible = H - TOP - 8;
        boolean searching = !SEARCH.text.isBlank();
        int total;
        if (searching) total = drawModules(d, Lumen.modules().search(SEARCH.text), true, visible);
        else if (page < 6) total = drawModules(d, Lumen.modules().inCategory(Category.values()[page]), false, visible);
        else if (page == PAGE_PROFILES) total = drawProfiles(d);
        else if (page == PAGE_FRIENDS) total = drawFriends(d);
        else if (page == PAGE_SAFETY) total = drawSafety(d);
        else if (page == PAGE_WAYPOINTS) total = drawWaypoints(d);
        else total = drawBinds(d);
        UI.unclip();
        int idx = searching ? 15 : page;
        float max = Math.max(0, total - visible);
        SCROLL_TARGET[idx] = (float) MathUtil.clamp(SCROLL_TARGET[idx], 0, max);
        SCROLL[idx] = MathUtil.approach(SCROLL[idx], SCROLL_TARGET[idx], 18f, dt);
        if (max > 0) {
            int trackH = visible - 4, thumb = Math.max(24, Math.round(trackH * visible / (float) total));
            int ty = TOP + Math.round((trackH - thumb) * (SCROLL[idx] / max));
            d.round(W - 8, ty, 3, thumb, 2, 0x55FFFFFF);
        }
        if (System.currentTimeMillis() < statusUntil) {
            int sw = d.width(status, true) + 24;
            d.round(W / 2 - sw / 2, H - 34, sw, 22, 8, 0xEE000000 | Theme.CARD_HOVER);
            d.centered(status, W / 2, H - 27, Theme.TEXT, true);
        }
    }

    private void say(String message) {
        status = message;
        statusUntil = System.currentTimeMillis() + 2500;
    }

    private int scrollKey() { return SEARCH.text.isBlank() ? page : 15; }
    private int scroll() { return Math.round(SCROLL[scrollKey()]); }

    // ------------------------------------------------------------------ chrome

    private void drawSidebar(Draw d) {
        d.roundGradient(16, 12, 24, 24, 7, Theme.ACCENT, Theme.ACCENT2);
        Icons.draw(d, new String[] {"........", ".##.....", ".##.....", ".##.....", ".##.....", ".#####..", ".#####..", "........"}, 20, 16, 2, 0xFFFFFFFF);
        d.text("Lumen", 48, 14, Theme.TEXT, true);
        d.text("MC " + Lumen.TARGET_MINECRAFT, 48, 25, Theme.FAINT);

        int y = 50;
        for (int i = 0; i < PAGE_NAMES.length; i++) {
            if (i == 6) {
                d.rect(14, y + 3, SIDEBAR - 28, 1, Theme.BORDER);
                y += 10;
            }
            boolean sel = page == i && SEARCH.text.isBlank();
            boolean over = UI.hover(8, y, SIDEBAR - 16, 28);
            float t = UI.anim(Map.entry("nav", i), sel ? 1f : over ? 0.4f : 0f, 18f);
            if (t > 0.01f) d.round(8, y, SIDEBAR - 16, 28, 8, Colors.fade(Theme.CARD_HOVER, t));
            if (sel) d.roundGradient(8, y + 6, 3, 16, 1, Theme.ACCENT, Theme.ACCENT2);
            String[] icon = i < 6 ? Icons.of(Category.values()[i]) : new String[][] {Icons.PROFILES, Icons.FRIENDS, Icons.SAFETY, Icons.WAYPOINTS, Icons.BINDS}[i - 6];
            Icons.draw(d, icon, 20, y + 6, 2, Colors.mix(Theme.DIM, Theme.ACCENT2, t));
            d.text(PAGE_NAMES[i], 44, y + 10, Colors.mix(Theme.DIM, Theme.TEXT, Math.max(t, over ? 0.7f : 0f)), sel);
            final int target = i;
            UI.hit(8, y, SIDEBAR - 16, 28, b -> {
                if (b != 0) return false;
                page = target;
                SEARCH.set("");
                UI.stopEditing();
                return true;
            });
            y += 29;
        }
        // safety state chip at the bottom
        SafetyGate.State st = Lumen.gate().state();
        int color = switch (st) { case BLOCKED -> Theme.DANGER; case NO_WORLD -> Theme.DIM; default -> Theme.OK; };
        String label = switch (st) { case NO_WORLD -> "No world"; case SINGLEPLAYER -> "Single-player"; case TEST_SERVER -> "Test server"; case BLOCKED -> "Restricted off"; };
        d.round(12, H - 30, SIDEBAR - 24, 20, 8, Theme.CARD);
        d.circle(23, H - 20, 3, color);
        d.text(label, 32, H - 24, Theme.DIM);
    }

    private void drawHeader(Draw d) {
        int sbw = 220;
        Widgets.textBox(UI, SEARCH, CONTENT_X, 12, sbw, 26, "Search modules\u2026");
        SEARCH.onChange = () -> { SCROLL_TARGET[15] = 0; SCROLL[15] = 0; };
        int bx = W - 12 - 26;
        Widgets.button(UI, bx, 12, 26, 26, "\u2715", 0, this::onClose);
        bx -= 92;
        Widgets.button(UI, bx, 12, 86, 26, "HUD Editor", 1, () -> Minecraft.getInstance().setScreen(new HudEditorScreen(this)));
        String title = !SEARCH.text.isBlank() ? "Results" : PAGE_NAMES[page];
        d.text(title, bx - 12 - d.width(title, true), 21, Theme.DIM, true);
    }

    // ------------------------------------------------------------------ modules

    private int drawModules(Draw d, List<Module> list, boolean showCategory, int visible) {
        int y = TOP - scroll();
        int start = y;
        if (list.isEmpty()) {
            d.centered("No modules found", CONTENT_X + CONTENT_W / 2, TOP + 40, Theme.FAINT, false);
            return 0;
        }
        for (Module m : list) y += drawCard(d, m, CONTENT_X, y, CONTENT_W - 6, showCategory) + 8;
        return y - start;
    }

    private static int settingsContentHeight(Module m) {
        int h = 10;
        for (Setting<?> s : m.settings()) if (s.isVisible()) h += Widgets.settingHeight(UI, s);
        return h + 40;
    }

    private int drawCard(Draw d, Module m, int x, int y, int w, boolean showCategory) {
        boolean expanded = UI.isOpen(m);
        float exp = UI.anim(Map.entry("exp", m), expanded ? 1f : 0f, 15f);
        int extra = exp < 0.01f ? 0 : Math.round(exp * settingsContentHeight(m));
        int h = CARD_H + extra;
        if (!UI.visible(x, y, w, h)) return h;

        boolean hover = UI.hover(x, y, w, CARD_H);
        float hv = UI.anim(Map.entry("hover", m), hover ? 1f : 0f, 20f);
        float on = UI.anim(Map.entry("on", m), m.enabled() ? 1f : 0f, 16f);
        int bg = Colors.mix(Colors.mix(Theme.CARD, Theme.CARD_HOVER, hv), Colors.mix(Theme.CARD, Theme.ACCENT, 0.12f), on * 0.8f);
        d.shadow(x, y, w, h, 9, 5, Theme.SHADOW);
        d.round(x, y, w, h, 9, bg);
        if (on > 0.02f) d.roundGradient(x, y + 8, 3, CARD_H - 16, 1, Colors.fade(Theme.ACCENT, on), Colors.fade(Theme.ACCENT2, on));

        // icon tile
        int ix = x + 12, iy = y + 9;
        if (on > 0.02f) d.roundGradient(ix, iy, 24, 24, 7, Colors.mix(Theme.TRACK, Theme.ACCENT, on), Colors.mix(Theme.TRACK, Theme.ACCENT2, on));
        else d.round(ix, iy, 24, 24, 7, Theme.TRACK);
        Icons.draw(d, Icons.of(m.category()), ix + 4, iy + 4, 2, Colors.mix(Theme.DIM, 0xFFFFFFFF, on));

        int tx = x + 46;
        boolean blocked = m.restricted() && Lumen.gate().state() == SafetyGate.State.BLOCKED;
        int right = x + w - 14;
        if (m.isAction()) {
            Widgets.button(UI, right - 56, y + 11, 56, 20, "Open", 1, () -> Lumen.modules().setEnabled(m, true));
            right -= 66;
        } else {
            Widgets.toggle(UI, Map.entry("sw", m), right - 30, y + 13, m.enabled(), () -> Lumen.modules().toggle(m));
            right -= 40;
        }
        // settings arrow
        boolean hasSettings = !m.isAction() || !m.settings().isEmpty();
        if (hasSettings) {
            boolean over = UI.hover(right - 18, y + 10, 22, 22);
            d.centered(expanded ? "\u25BC" : "\u25B6", right - 7, y + 17, over ? Theme.TEXT : Theme.DIM, false);
            UI.hit(right - 18, y + 8, 24, 26, b -> { if (b != 0) return false; toggleExpanded(m); return true; });
            right -= 26;
        }
        if (m.restricted()) {
            String tag = blocked ? "LOCKED" : "PRIVATE";
            int tw = d.width(tag, true) + 12;
            d.round(right - tw, y + 14, tw, 14, 7, Colors.withAlpha(blocked ? Theme.DANGER : Theme.WARN, 45));
            d.text(tag, right - tw + 6, y + 17, blocked ? Theme.DANGER : Theme.WARN, true);
            right -= tw + 8;
        }
        if (m.key() != Keys.NONE) {
            String k = Widgets.keyName(m.key());
            int kw = d.width(k) + 10;
            d.round(right - kw, y + 14, kw, 14, 5, Theme.TRACK);
            d.text(k, right - kw + 5, y + 17, Theme.DIM);
            right -= kw + 8;
        }
        d.text(d.fit(m.name() + (m.suffix().isEmpty() ? "" : "  " + m.suffix()), right - tx, true), tx, y + 9, Colors.mix(Theme.TEXT, 0xFFFFFFFF, on), true);
        String sub = showCategory ? m.category().title + "  \u2022  " + m.description() : m.description();
        d.text(d.fit(sub, right - tx, false), tx, y + 23, Theme.DIM);

        UI.hit(x, y, w, CARD_H, b -> {
            if (b == 0) { Lumen.modules().setEnabled(m, m.isAction() || !m.enabled()); return true; }
            if (b == 1) { toggleExpanded(m); return true; }
            return false;
        });

        if (exp > 0.02f) {
            int sy = y + CARD_H;
            UI.clip(x, sy, w, extra);
            d.rect(x + 12, sy - 1, w - 24, 1, Colors.withAlpha(0xFFFFFFFF, 14));
            int cy = sy + 8;
            for (Setting<?> s : m.settings()) {
                if (!s.isVisible()) continue;
                cy += Widgets.setting(UI, s, x + 16, cy, w - 32);
            }
            drawModuleFooter(d, m, x + 16, cy + 4, w - 32);
            UI.unclip();
            UI.clip(CONTENT_X - 4, TOP - 2, CONTENT_W + 8, H - TOP - 6);
        }
        return h;
    }

    private void toggleExpanded(Module m) { UI.toggleOpen(m); }

    private void drawModuleFooter(Draw d, Module m, int x, int y, int w) {
        d.text("Keybind", x, y + 6, Theme.TEXT);
        boolean listeningHere = listening == m;
        String label = listeningHere ? "Press a key\u2026" : Widgets.keyName(m.key());
        int kw = 92;
        int kx = x + w - kw - 90 - 8 - 62;
        Widgets.button(UI, kx, y, kw, 20, label, listeningHere ? 1 : 0, () -> listening = listeningHere ? null : m);
        if (!m.isAction()) {
            d.text("Hold", kx + kw + 12, y + 6, Theme.DIM);
            Widgets.toggle(UI, Map.entry("hold", m), kx + kw + 40, y + 2, m.holdToActivate(), () -> m.setHoldToActivate(!m.holdToActivate()));
        }
        Widgets.button(UI, x + w - 58, y, 58, 20, "Reset", 2, () -> { m.resetSettings(); say(m.name() + " reset"); });
    }

    // ------------------------------------------------------------------ pages

    private int row(Draw d, int y, int h) {
        d.round(CONTENT_X, y, CONTENT_W - 6, h, 9, Theme.CARD);
        return y;
    }

    private int pageHeader(Draw d, String title, String sub) {
        int y = TOP - scroll();
        d.text(title, CONTENT_X + 2, y, Theme.TEXT, true);
        d.text(d.fit(sub, CONTENT_W - 10, false), CONTENT_X + 2, y + 13, Theme.DIM);
        return y + 32;
    }

    private int drawProfiles(Draw d) {
        int top = TOP - scroll();
        int y = pageHeader(d, "Configuration profiles", "Everything saves automatically. A profile stores module states, settings and keybinds.");
        int w = CONTENT_W - 6;
        Widgets.button(UI, CONTENT_X, y, 100, 24, "Save now", 1, () -> { Lumen.config().save(); say("Saved profile " + Lumen.config().activeProfile()); });
        Widgets.button(UI, CONTENT_X + 108, y, 150, 24, "Reset to defaults", 2, () -> { Lumen.config().resetProfile(); say("Profile reset"); });
        y += 34;
        Widgets.textBox(UI, PROFILE_NAME, CONTENT_X, y, w - 120, 26, "New profile name (copies the current one)");
        Widgets.button(UI, CONTENT_X + w - 112, y, 112, 26, "Create", 1, this::createProfile);
        y += 38;
        for (String name : Lumen.config().profiles()) {
            boolean active = name.equalsIgnoreCase(Lumen.config().activeProfile());
            row(d, y, 38);
            d.text(name, CONTENT_X + 14, y + 15, Theme.TEXT, true);
            int rx = CONTENT_X + w - 12;
            if (active) {
                d.round(rx - 54, y + 11, 54, 16, 8, Colors.withAlpha(Theme.OK, 50));
                d.centered("ACTIVE", rx - 27, y + 15, Theme.OK, true);
            } else {
                Widgets.button(UI, rx - 62, y + 8, 62, 22, "Delete", 2, () -> { Lumen.config().deleteProfile(name); say("Deleted " + name); });
                Widgets.button(UI, rx - 132, y + 8, 62, 22, "Load", 1, () -> { if (Lumen.config().switchProfile(name)) say("Loaded " + name); });
            }
            y += 46;
        }
        return y - top;
    }

    private void createProfile() {
        String name = PROFILE_NAME.text.trim();
        if (Lumen.config().createProfile(name)) { say("Created profile " + name); PROFILE_NAME.set(""); }
        else say("Invalid or existing name");
    }

    private int drawFriends(Draw d) {
        int top = TOP - scroll();
        int y = pageHeader(d, "Friends", "Friends are never targeted by combat modules and are highlighted in ESP, tracers and chat.");
        int w = CONTENT_W - 6;
        Widgets.textBox(UI, FRIEND_NAME, CONTENT_X, y, w - 120, 26, "Player name");
        Widgets.button(UI, CONTENT_X + w - 112, y, 112, 26, "Add friend", 1, this::addFriend);
        y += 38;
        for (String name : Lumen.friends().all()) {
            row(d, y, 34);
            d.circle(CONTENT_X + 20, y + 17, 5, Theme.OK);
            d.text(name, CONTENT_X + 34, y + 13, Theme.TEXT, true);
            Widgets.button(UI, CONTENT_X + w - 76, y + 6, 64, 22, "Remove", 2, () -> Lumen.friends().remove(name));
            y += 42;
        }
        if (Lumen.friends().all().isEmpty()) { d.text("No friends yet", CONTENT_X + 4, y + 4, Theme.FAINT); y += 26; }
        var connection = Minecraft.getInstance().getConnection();
        if (connection != null) {
            d.text("Players online", CONTENT_X + 2, y + 4, Theme.DIM, true);
            y += 20;
            for (PlayerInfo info : connection.getOnlinePlayers()) {
                String name = info.getProfile().name();
                if (Lumen.friends().contains(name) || name.equalsIgnoreCase(Minecraft.getInstance().player.getGameProfile().name())) continue;
                row(d, y, 30);
                d.text(name, CONTENT_X + 14, y + 11, Theme.TEXT);
                Widgets.button(UI, CONTENT_X + w - 76, y + 4, 64, 22, "Add", 1, () -> Lumen.friends().add(name));
                y += 36;
            }
        }
        return y - top;
    }

    private void addFriend() {
        if (Lumen.friends().add(FRIEND_NAME.text.trim())) { say("Added " + FRIEND_NAME.text.trim()); FRIEND_NAME.set(""); }
        else say("Invalid name or already a friend");
    }

    private int drawSafety(Draw d) {
        int top = TOP - scroll();
        int y = pageHeader(d, "Safety", "Modules marked PRIVATE run only where they cannot affect other players.");
        int w = CONTENT_W - 6;
        SafetyGate.State st = Lumen.gate().state();
        String[] info = switch (st) {
            case NO_WORLD -> new String[] {"Not in a world", "Restricted modules switch on automatically once you enter an allowed world."};
            case SINGLEPLAYER -> new String[] {"Single-player", "All modules are available."};
            case TEST_SERVER -> new String[] {"Private test server", "All modules are available on this server."};
            case BLOCKED -> new String[] {"Restricted modules are switched off", "This server is not on your authorized list, or it is on the public internet."};
        };
        row(d, y, 52);
        d.circle(CONTENT_X + 20, y + 26, 5, st == SafetyGate.State.BLOCKED ? Theme.DANGER : st == SafetyGate.State.NO_WORLD ? Theme.DIM : Theme.OK);
        d.text(info[0], CONTENT_X + 36, y + 12, Theme.TEXT, true);
        d.text(d.fit(info[1], w - 50, false), CONTENT_X + 36, y + 28, Theme.DIM);
        y += 62;
        d.text("Authorized private servers", CONTENT_X + 2, y, Theme.DIM, true);
        y += 18;
        Widgets.textBox(UI, SERVER_ADDR, CONTENT_X, y, w - 120, 26, "Address as in the server list, e.g. 192.168.1.20");
        Widgets.button(UI, CONTENT_X + w - 112, y, 112, 26, "Authorize", 1, this::authorize);
        y += 38;
        for (String address : Lumen.gate().authorized()) {
            row(d, y, 34);
            d.text(address, CONTENT_X + 14, y + 13, Theme.TEXT);
            Widgets.button(UI, CONTENT_X + w - 76, y + 6, 64, 22, "Revoke", 2, () -> { Lumen.gate().revoke(address); Lumen.config().markDirty(); if (Minecraft.getInstance().level != null) Lumen.newWorldState(Minecraft.getInstance()); });
            y += 42;
        }
        if (Lumen.gate().authorized().isEmpty()) { d.text("None. Only addresses on a private network (192.168.x.x, 10.x.x.x, 172.16-31.x.x) can be authorized.", CONTENT_X + 4, y + 2, Theme.FAINT); y += 24; }
        return y - top;
    }

    private void authorize() {
        String a = SERVER_ADDR.text.trim();
        if (a.isEmpty()) { say("Enter an address first"); return; }
        Lumen.gate().authorize(a);
        Lumen.config().markDirty();
        SERVER_ADDR.set("");
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) Lumen.newWorldState(mc);
        say("Authorized " + a + " (works only if it is a private-network address)");
    }

    private int drawWaypoints(Draw d) {
        int top = TOP - scroll();
        int y = pageHeader(d, "Waypoints", "Saved per world. Enable the Waypoints module to see them in the game.");
        int w = CONTENT_W - 6;
        Widgets.textBox(UI, WAYPOINT_NAME, CONTENT_X, y, w - 170, 26, "Waypoint name");
        Widgets.button(UI, CONTENT_X + w - 162, y, 162, 26, "Add at my position", 1, this::addWaypoint);
        y += 38;
        String world = pl.lumen.client.module.visuals.WaypointsModule.worldId();
        for (Waypoints.Waypoint wp : Lumen.waypoints().all()) {
            boolean here = wp.world().equals(world);
            row(d, y, 38);
            d.circle(CONTENT_X + 20, y + 19, 5, wp.color() | 0xFF000000);
            d.text(wp.name(), CONTENT_X + 34, y + 8, here ? Theme.TEXT : Theme.DIM, true);
            d.text(wp.x() + ", " + wp.y() + ", " + wp.z() + "  \u2022  " + wp.dimension(), CONTENT_X + 34, y + 22, Theme.DIM);
            Widgets.button(UI, CONTENT_X + w - 76, y + 8, 64, 22, "Delete", 2, () -> Lumen.waypoints().remove(wp));
            y += 46;
        }
        if (Lumen.waypoints().all().isEmpty()) { d.text("No waypoints yet", CONTENT_X + 4, y + 4, Theme.FAINT); y += 26; }
        return y - top;
    }

    private void addWaypoint() {
        var p = Minecraft.getInstance().player;
        String name = WAYPOINT_NAME.text.trim();
        if (p == null) { say("Join a world first"); return; }
        if (name.isEmpty()) name = "Waypoint " + (Lumen.waypoints().all().size() + 1);
        Lumen.waypoints().add(new Waypoints.Waypoint(name, p.getBlockX(), p.getBlockY(), p.getBlockZ(),
                pl.lumen.client.module.visuals.WaypointsModule.worldId(), pl.lumen.client.module.visuals.WaypointsModule.dimensionId(), 0x35C2FF));
        WAYPOINT_NAME.set("");
        say("Waypoint added");
    }

    private int drawBinds(Draw d) {
        int top = TOP - scroll();
        int y = pageHeader(d, "Keybinds", "Click a key, then press the new one. Escape clears it.");
        int w = CONTENT_W - 6;
        row(d, y, 34);
        d.text("Open this menu", CONTENT_X + 14, y + 13, Theme.TEXT, true);
        boolean lm = "menu".equals(listening);
        Widgets.button(UI, CONTENT_X + w - 140, y + 6, 128, 22, lm ? "Press a key\u2026" : Widgets.keyName(Lumen.config().menuKey()), lm ? 1 : 0, () -> listening = lm ? null : "menu");
        y += 42;
        for (Category c : Category.values()) {
            d.text(c.title, CONTENT_X + 2, y + 2, Theme.DIM, true);
            y += 18;
            for (Module m : Lumen.modules().inCategory(c)) {
                row(d, y, 30);
                d.text(m.name(), CONTENT_X + 14, y + 11, Theme.TEXT);
                boolean l = listening == m;
                Widgets.button(UI, CONTENT_X + w - 140, y + 4, 128, 22, l ? "Press a key\u2026" : Widgets.keyName(m.key()), l ? 1 : 0, () -> listening = l ? null : m);
                y += 34;
            }
            y += 6;
        }
        return y - top;
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int lx = (int) Math.floor((event.x() - originX) / scale), ly = (int) Math.floor((event.y() - originY) / scale);
        UI.focus = null;
        listening = event.button() == 0 || event.button() == 1 ? listening : null;
        windowDrag = false;
        boolean used = UI.click(lx, ly, event.button());
        if (windowDrag) {
            dragOffX = event.x() - centerX;
            dragOffY = event.y() - centerY;
        }
        return used || super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (windowDrag) {
            centerX = event.x() - dragOffX;
            centerY = event.y() - dragOffY;
            return true;
        }
        if (UI.dragger != null) {
            UI.dragger.drag((event.x() - originX) / scale, (event.y() - originY) / scale);
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        windowDrag = false;
        UI.dragger = null;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        SCROLL_TARGET[scrollKey()] -= (float) scrollY * 40;
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        if (listening != null) {
            if (listening instanceof Module m) m.setKey(key == GLFW.GLFW_KEY_ESCAPE ? Keys.NONE : key);
            else if (key != GLFW.GLFW_KEY_ESCAPE) Lumen.config().setMenuKey(key);
            listening = null;
            return true;
        }
        if (UI.focus != null) {
            if (key == GLFW.GLFW_KEY_ESCAPE) { UI.focus = null; return true; }
            if (UI.focus.key(key, event.modifiers())) return true;
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE || key == Lumen.config().menuKey()) { onClose(); return true; }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (UI.focus != null) { UI.focus.type(event.codepoint()); return true; }
        return super.charTyped(event);
    }

    @Override
    public void onClose() {
        UI.stopEditing();
        Lumen.config().markDirty();
        Minecraft.getInstance().setScreen(null);
    }

    /** Tiny indirection so rendering code reads cleanly. */
    private static final class Config {
        static void save(ConfigManager c) { c.tick(); }
    }
}
