package pl.lumen.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import pl.lumen.client.core.SafetyGate;
import pl.lumen.client.event.Events;
import pl.lumen.client.hud.HudRenderer;
import pl.lumen.client.module.misc.CustomChat;
import pl.lumen.client.module.misc.SessionTracker;

public final class LumenClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Lumen.init();
        SessionTracker.register(Lumen.bus());
        HudRenderer.register();

        ClientTickEvents.START_CLIENT_TICK.register(mc -> {
            if (mc.player != null && mc.level != null) Lumen.bus().post(new Events.PreTick());
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            Lumen.config().tick();
            if (mc.player == null || mc.level == null) return;
            if (Lumen.gate().state() == SafetyGate.State.NO_WORLD) Lumen.newWorldState(mc);
            Lumen.bus().post(new Events.Tick());
        });
        ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> Lumen.onJoin(mc));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> Lumen.onLeave());
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(context -> {
            if (Minecraft.getInstance().level != null) Lumen.bus().post(new Events.Render3D(Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false)));
        });
        ClientSendMessageEvents.ALLOW_CHAT.register(message -> !CustomChat.handleCommand(message));
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> {
            Lumen.config().save();
            Lumen.modules().shutdown();
        });
    }
}
