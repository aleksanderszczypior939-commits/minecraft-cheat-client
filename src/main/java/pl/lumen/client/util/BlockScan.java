package pl.lumen.client.util;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.multiplayer.ClientLevel;

/** Searches loaded chunks for blocks, skipping whole sections whose palette cannot match. */
public final class BlockScan {
    private BlockScan() {}

    public interface Hit { void found(BlockPos pos, BlockState state); }

    public static void scan(ClientLevel level, BlockPos center, int radius, Predicate<BlockState> test, Hit hit) {
        int minCx = (center.getX() - radius) >> 4, maxCx = (center.getX() + radius) >> 4;
        int minCz = (center.getZ() - radius) >> 4, maxCz = (center.getZ() + radius) >> 4;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int cx = minCx; cx <= maxCx; cx++) {
            for (int cz = minCz; cz <= maxCz; cz++) {
                ChunkAccess access = level.getChunk(cx, cz, ChunkStatus.FULL, false);
                if (!(access instanceof LevelChunk chunk)) continue;
                LevelChunkSection[] sections = chunk.getSections();
                for (int i = 0; i < sections.length; i++) {
                    LevelChunkSection section = sections[i];
                    if (section == null || section.hasOnlyAir() || !section.maybeHas(test)) continue;
                    int baseY = chunk.getMinY() + i * 16;
                    if (baseY + 15 < center.getY() - radius || baseY > center.getY() + radius) continue;
                    for (int y = 0; y < 16; y++) {
                        for (int z = 0; z < 16; z++) {
                            for (int x = 0; x < 16; x++) {
                                BlockState state = section.getBlockState(x, y, z);
                                if (!test.test(state)) continue;
                                pos.set((cx << 4) + x, baseY + y, (cz << 4) + z);
                                if (Math.abs(pos.getX() - center.getX()) <= radius && Math.abs(pos.getZ() - center.getZ()) <= radius
                                        && Math.abs(pos.getY() - center.getY()) <= radius) hit.found(pos, state);
                            }
                        }
                    }
                }
            }
        }
    }
}
