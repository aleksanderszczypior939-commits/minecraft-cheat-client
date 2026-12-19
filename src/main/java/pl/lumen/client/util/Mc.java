package pl.lumen.client.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

public final class Mc {
    private Mc() {}

    public static Minecraft mc() { return Minecraft.getInstance(); }
    public static LocalPlayer player() { return mc().player; }
    public static ClientLevel level() { return mc().level; }
    public static boolean inWorld() { return mc().player != null && mc().level != null; }

    /** Prints a line into the local chat only. */
    public static void say(String message) {
        Minecraft mc = mc();
        if (mc.gui != null) mc.gui.getChat().addMessage(Component.literal("§7[§bLumen§7] §f" + message));
    }
}
