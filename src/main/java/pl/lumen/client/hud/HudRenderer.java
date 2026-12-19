package pl.lumen.client.hud;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import pl.lumen.client.Lumen;
import pl.lumen.client.core.HudLayout;
import pl.lumen.client.core.Module;
import pl.lumen.client.gfx.Draw;
import pl.lumen.client.gui.ClickGui;
import pl.lumen.client.module.misc.ClientNotifications;
import pl.lumen.client.module.visuals.CustomCrosshair;

public final class HudRenderer {
    private HudRenderer() {}

    public static void register() {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("lumen", "hud"), HudRenderer::render);
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, previous -> (graphics, delta) -> {
            if (!CustomCrosshair.replacesVanilla()) previous.render(graphics, delta);
        });
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null) return;
        if (mc.screen instanceof ClickGui || mc.screen instanceof HudEditorScreen) return;
        Draw d = new Draw(graphics);
        float partial = delta.getGameTimeDeltaPartialTick(false);
        try {
            pl.lumen.client.util.Gizmo3d.flush(d);
        } catch (RuntimeException e) {
            Lumen.warn("World overlay failed: " + e);
        }
        for (Module m : Lumen.modules().all()) {
            if (m instanceof HudModule h && h.active()) drawElement(d, h, false, partial, false);
        }
        for (Module m : Lumen.modules().all()) {
            if (m instanceof Overlay o && m.active()) {
                try {
                    o.drawOverlay(d, graphics.guiWidth(), graphics.guiHeight(), partial);
                } catch (RuntimeException e) {
                    Lumen.modules().fail(m, e);
                }
            }
        }
        ClientNotifications.draw(d, graphics.guiWidth(), graphics.guiHeight());
    }

    /** Pixel rectangle {x, y, w, h} of an element on a screen of the given size. */
    public static int[] bounds(Draw d, HudModule h, boolean preview, int screenW, int screenH) {
        float s = h.scale.asFloat();
        int w = Math.max(1, Math.round(h.width(d, preview) * s));
        int ht = Math.max(1, Math.round(h.height(d, preview) * s));
        return new int[] {HudLayout.resolve(h.posX.get(), screenW, w), HudLayout.resolve(h.posY.get(), screenH, ht), w, ht};
    }

    public static void drawElement(Draw d, HudModule h, boolean preview, float partial, boolean dimmed) {
        int[] b = bounds(d, h, preview, d.g.guiWidth(), d.g.guiHeight());
        float old = d.alpha;
        d.alpha = old * h.opacity.asFloat() * (dimmed ? 0.45f : 1f);
        d.g.pose().pushMatrix();
        d.g.pose().translate(b[0], b[1]);
        d.g.pose().scale(h.scale.asFloat(), h.scale.asFloat());
        try {
            h.draw(d, preview, partial);
        } catch (RuntimeException e) {
            // an element must never break the whole HUD
            Lumen.modules().fail(h, e);
        } finally {
            d.g.pose().popMatrix();
            d.alpha = old;
        }
    }
}
