package pl.lumen.client.event;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;

/** Events posted on the client event bus. */
public final class Events {
    private Events() {}

    /** End of a client tick while a world is loaded. */
    public static final class Tick {}

    /** Start of a client tick while a world is loaded, before the player is ticked. */
    public static final class PreTick {}

    public record Attack(Entity target) {}

    public record BlockBreak(BlockPos pos) {}

    /** World rendering is under way; modules may submit gizmos. */
    public record Render3D(float partialTick) {}

    public record Key(int key, int action) {}

    public record WorldJoin() {}

    public record WorldLeave() {}
}
