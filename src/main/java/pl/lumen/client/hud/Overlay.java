package pl.lumen.client.hud;

import pl.lumen.client.gfx.Draw;

/** A module that draws straight onto the screen (not movable in the HUD editor). */
public interface Overlay {
    void drawOverlay(Draw d, int screenW, int screenH, float partialTick);
}
