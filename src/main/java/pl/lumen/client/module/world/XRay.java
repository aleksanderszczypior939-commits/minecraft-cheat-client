package pl.lumen.client.module.world;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import pl.lumen.client.core.*;
import pl.lumen.client.core.Module;
import pl.lumen.client.module.player.Fullbright;
import pl.lumen.client.util.Mc;

/**
 * Hides every block face except those of the chosen ores, so ores show through the terrain.
 * Works by changing which faces the chunk builder emits, then rebuilding the loaded chunks.
 */
public final class XRay extends Module {
    private static volatile XRay instance;
    private final Map<Block, Boolean> cache = new ConcurrentHashMap<>();
    private final Setting.Bool coal = add(new Setting.Bool("Coal", "", true));
    private final Setting.Bool iron = add(new Setting.Bool("Iron", "", true));
    private final Setting.Bool copper = add(new Setting.Bool("Copper", "", true));
    private final Setting.Bool gold = add(new Setting.Bool("Gold", "", true));
    private final Setting.Bool redstone = add(new Setting.Bool("Redstone", "", true));
    private final Setting.Bool lapis = add(new Setting.Bool("Lapis", "", true));
    private final Setting.Bool diamond = add(new Setting.Bool("Diamond", "", true));
    private final Setting.Bool emerald = add(new Setting.Bool("Emerald", "", true));
    private final Setting.Bool quartz = add(new Setting.Bool("Quartz", "", true));
    private final Setting.Bool debris = add(new Setting.Bool("Ancient debris", "", true));
    private final Setting.Bool containers = add(new Setting.Bool("Chests & spawners", "", false));
    private final Setting.Bool bright = add(new Setting.Bool("Brighten", "Light up dark caves so ores can be seen", true));

    public XRay() {
        super("xray", "X-Ray", "Shows only ores through the terrain. Single-player and private test servers only.", Category.WORLD, true);
        for (Setting<?> s : settings()) s.onChange(this::reload);
    }

    public static boolean isRendering() { return instance != null; }

    public static boolean visible(BlockState state) {
        XRay x = instance;
        return x != null && x.cache.computeIfAbsent(state.getBlock(), x::compute);
    }

    private boolean compute(Block block) {
        String id = BuiltInRegistries.BLOCK.getKey(block).getPath();
        if (id.equals("ancient_debris")) return debris.get();
        if (containers.get() && (id.equals("spawner") || id.equals("trial_spawner") || id.endsWith("chest") || id.equals("barrel"))) return true;
        if (!id.endsWith("_ore")) return false;
        if (id.contains("coal")) return coal.get();
        if (id.contains("iron")) return iron.get();
        if (id.contains("copper")) return copper.get();
        if (id.contains("gold")) return gold.get();
        if (id.contains("redstone")) return redstone.get();
        if (id.contains("lapis")) return lapis.get();
        if (id.contains("diamond")) return diamond.get();
        if (id.contains("emerald")) return emerald.get();
        if (id.contains("quartz")) return quartz.get();
        return true;
    }

    private void reload() {
        cache.clear();
        Minecraft mc = Minecraft.getInstance();
        if (instance == this && mc.levelRenderer != null) mc.execute(() -> { if (mc.level != null) mc.levelRenderer.allChanged(); });
    }

    @Override protected void onEnable() {
        cache.clear();
        instance = this;
        var mc = Mc.mc();
        mc.smartCull = false;
        if (bright.get()) Fullbright.acquire(12);
        if (mc.level != null) mc.levelRenderer.allChanged();
    }

    @Override protected void onDisable() {
        if (instance == this) instance = null;
        var mc = Mc.mc();
        mc.smartCull = true;
        if (bright.get()) Fullbright.release();
        if (mc.level != null) mc.levelRenderer.allChanged();
    }
}
