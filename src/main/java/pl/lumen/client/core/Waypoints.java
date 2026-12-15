package pl.lumen.client.core;

import java.util.*;

public final class Waypoints {
    /** @param world identifies the save or server the waypoint belongs to */
    public record Waypoint(String name, int x, int y, int z, String world, String dimension, int color) {}

    private final List<Waypoint> list = new ArrayList<>();
    private Runnable onChange = () -> {};

    public void onChange(Runnable r) { onChange = r; }

    public void add(Waypoint w) {
        list.removeIf(o -> o.name().equalsIgnoreCase(w.name()) && o.world().equals(w.world()) && o.dimension().equals(w.dimension()));
        list.add(w);
        onChange.run();
    }

    public void remove(Waypoint w) {
        if (list.remove(w)) onChange.run();
    }

    public List<Waypoint> in(String world, String dimension) {
        return list.stream().filter(w -> w.world().equals(world) && w.dimension().equals(dimension)).toList();
    }

    public List<Waypoint> all() { return List.copyOf(list); }
    void replaceAll(List<Waypoint> items) { list.clear(); list.addAll(items); }
}
