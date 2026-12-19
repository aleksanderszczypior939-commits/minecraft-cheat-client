package pl.lumen.client.hud;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import pl.lumen.client.Lumen;
import pl.lumen.client.core.HudLayout;
import pl.lumen.client.gfx.Draw;
import pl.lumen.client.gfx.Theme;
import pl.lumen.client.gui.ClickGui;
import pl.lumen.client.gui.Ui;
import pl.lumen.client.gui.Widgets;

/** Drag, resize and restyle HUD elements on top of the live game. */
public final class HudEditorScreen extends Screen {
    private static final int PANEL_W = 190;
    private final Ui ui = new Ui();
    private final Screen parent;
    private HudModule selected;
    private HudModule dragging;
    private int grabX, grabY;
    private long last = System.nanoTime();
    private final float[] listScroll = new float[1];

    public HudEditorScreen(Screen parent) {
        super(Component.literal("HUD Editor"));
        this.parent = parent;
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        g.fill(0, 0, width, height, 0x66080910);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g, mx, my, partial);
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - last) / 1e9f);
        last = now;
        Draw d = new Draw(g);
        ui.begin(d, mx, my, dt);
        List<HudModule> all = Lumen.hudModules();
        int guiW = width, guiH = height;
        // guides
        d.rect(guiW / 2, 0, 1, guiH, 0x22FFFFFF);
        d.rect(0, guiH / 2, guiW, 1, 0x22FFFFFF);
        for (HudModule h : all) {
            boolean on = h.active();
            HudRenderer.drawElement(d, h, true, partial, !on);
            int[] b = HudRenderer.bounds(d, h, true, guiW, guiH);
            boolean isSel = h == selected;
            boolean over = ui.hover(b[0], b[1], b[2], b[3]);
            int outline = isSel ? Theme.ACCENT2 : over ? 0xAAFFFFFF : on ? 0x44FFFFFF : 0x33FFFFFF;
            d.border(b[0] - 2, b[1] - 2, b[2] + 4, b[3] + 4, 4, outline);
            if (isSel) {
                d.round(b[0] + b[2] - 3, b[1] + b[3] - 3, 9, 9, 3, Theme.ACCENT2);
                ui.hit(b[0] + b[2] - 6, b[1] + b[3] - 6, 15, 15, bt -> {
                    if (bt != 0) return false;
                    int[] start = HudRenderer.bounds(d, h, true, guiW, guiH);
                    float baseScale = h.scale.asFloat();
                    double startW = Math.max(1, start[2]);
                    int sx = ui.mx;
                    ui.dragger = (px, py) -> {
                        double target = startW + (px - sx);
                        h.scale.set(baseScale * target / startW);
                    };
                    return true;
                });
            }
            ui.hit(b[0] - 2, b[1] - 2, b[2] + 4, b[3] + 4, bt -> {
                if (bt != 0) return false;
                selected = h;
                dragging = h;
                int[] cur = HudRenderer.bounds(d, h, true, guiW, guiH);
                grabX = ui.mx - cur[0];
                grabY = ui.my - cur[1];
                ui.dragger = (px, py) -> {
                    int[] cb = HudRenderer.bounds(d, h, true, guiW, guiH);
                    int nx = HudLayout.snap((int) px - grabX, guiW, cb[2], 4, 5);
                    int ny = HudLayout.snap((int) py - grabY, guiH, cb[3], 4, 5);
                    h.posX.set(HudLayout.toFraction(nx, guiW, cb[2]));
                    h.posY.set(HudLayout.toFraction(ny, guiH, cb[3]));
                };
                return true;
            });
        }
        drawPanel(d, all);
        String hint = "Drag to move \u2022 corner handle to resize \u2022 Esc to close";
        int hw = d.width(hint) + 20;
        d.round(width / 2 - hw / 2, 2, hw, 18, 6, 0xE0101118);
        d.centered(hint, width / 2, 6, Theme.DIM, false);
    }

    private void drawPanel(Draw d, List<HudModule> all) {
        int x = width - PANEL_W - 8, y = 8, h = height - 16, w = PANEL_W;
        d.shadow(x, y, w, h, 10, 10, Theme.SHADOW);
        d.round(x, y, w, h, 10, Theme.PANEL);
        d.border(x, y, w, h, 10, Theme.BORDER);
        d.text("HUD elements", x + 12, y + 10, Theme.TEXT, true);
        int ly = y + 30;
        int listH = Math.min(all.size() * 22, h / 2 - 20);
        ui.clip(x + 4, ly, w - 8, listH);
        int max = Math.max(0, all.size() * 22 - listH);
        listScroll[0] = Math.max(0, Math.min(max, listScroll[0]));
        int ry = ly - Math.round(listScroll[0]);
        for (HudModule m : all) {
            boolean sel = m == selected;
            boolean over = ui.hover(x + 6, ry, w - 12, 20);
            if (sel || over) d.round(x + 6, ry, w - 12, 20, 5, sel ? Theme.CARD_HOVER : Theme.CARD);
            d.text(d.fit(m.name(), w - 70, false), x + 12, ry + 6, m.active() ? Theme.TEXT : Theme.DIM);
            Widgets.toggle(ui, java.util.Map.entry("hudlist", m), x + w - 44, ry + 2, m.enabled(), () -> Lumen.modules().toggle(m));
            ui.hit(x + 6, ry, w - 56, 20, bt -> { if (bt != 0) return false; selected = m; return true; });
            ry += 22;
        }
        ui.unclip();
        int sy = ly + listH + 8;
        d.rect(x + 10, sy - 4, w - 20, 1, Theme.BORDER);
        if (selected == null) {
            d.text("Select an element", x + 12, sy + 6, Theme.FAINT);
            return;
        }
        HudModule m = selected;
        d.text(m.name(), x + 12, sy + 2, Theme.ACCENT2, true);
        int cy = sy + 20;
        Widgets.bool(ui, m.background, x + 12, cy, w - 24);
        cy += Widgets.ROW_BOOL;
        Widgets.slider(ui, m.scale, x + 12, cy, w - 24);
        cy += Widgets.ROW_NUMBER;
        Widgets.slider(ui, m.opacity, x + 12, cy, w - 24);
        cy += Widgets.ROW_NUMBER;
        cy += Widgets.color(ui, m.color, x + 12, cy, w - 24);
        for (var s : m.settings()) {
            if (s == m.scale || s == m.opacity || s == m.background || s == m.color || !s.isVisible()) continue;
            cy += Widgets.setting(ui, s, x + 12, cy, w - 24);
            if (cy > y + h - 40) break;
        }
        Widgets.button(ui, x + 12, y + h - 30, (w - 30) / 2, 20, "Reset", 0, () -> {
            m.posX.reset();
            m.posY.reset();
            m.scale.reset();
            m.opacity.reset();
        });
        Widgets.button(ui, x + 18 + (w - 30) / 2, y + h - 30, (w - 30) / 2, 20, "Back", 1, this::onClose);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        ui.focus = null;
        return ui.click(event.x(), event.y(), event.button()) || super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (ui.dragger != null) { ui.dragger.drag(event.x(), event.y()); return true; }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        ui.dragger = null;
        dragging = null;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        if (x > width - PANEL_W - 8) { listScroll[0] -= (float) sy * 22; return true; }
        if (selected != null) {
            selected.scale.set(selected.scale.get() + Math.signum(sy) * 0.05);
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (ui.focus != null && ui.focus.key(event.key(), event.modifiers())) return true;
        if (event.key() == GLFW.GLFW_KEY_ESCAPE) { onClose(); return true; }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (ui.focus != null) { ui.focus.type(event.codepoint()); return true; }
        return super.charTyped(event);
    }

    @Override
    public void onClose() {
        Lumen.config().markDirty();
        Minecraft.getInstance().setScreen(parent instanceof ClickGui ? parent : null);
    }
}
