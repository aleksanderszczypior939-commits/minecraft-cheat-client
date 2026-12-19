package pl.lumen.client.util;

import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.core.Holder;

/**
 * Helpers for changes that the server also has to agree with. In single-player the integrated
 * server is ours to adjust; on a remote server only the client side changes.
 */
public final class Server {
    private Server() {}

    /** Runs the action for our own player on the integrated server's thread (no-op on remote servers). */
    public static void withOwnPlayer(Consumer<ServerPlayer> action) {
        Minecraft mc = Mc.mc();
        IntegratedServer server = mc.getSingleplayerServer();
        if (server == null || mc.player == null) return;
        UUID id = mc.player.getUUID();
        server.executeIfPossible(() -> {
            ServerPlayer sp = server.getPlayerList().getPlayer(id);
            if (sp != null) action.accept(sp);
        });
    }

    public static boolean isSingleplayer() { return Mc.mc().hasSingleplayerServer(); }

    /** Sets an attribute on the client player and, in single-player, on the server player. */
    public static void setAttribute(Holder<Attribute> attribute, double value) {
        var player = Mc.player();
        if (player == null) return;
        AttributeInstance local = player.getAttribute(attribute);
        if (local != null && local.getBaseValue() != value) local.setBaseValue(value);
        withOwnPlayer(sp -> {
            AttributeInstance a = sp.getAttribute(attribute);
            if (a != null && a.getBaseValue() != value) a.setBaseValue(value);
        });
    }

    public static void resetAttribute(Holder<Attribute> attribute) {
        setAttribute(attribute, attribute.value().getDefaultValue());
    }
}
