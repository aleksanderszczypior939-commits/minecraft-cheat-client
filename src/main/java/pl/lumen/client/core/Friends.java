package pl.lumen.client.core;

import java.util.*;

public final class Friends {
    private final Map<String, String> names = new LinkedHashMap<>();
    private Runnable onChange = () -> {};

    public void onChange(Runnable r) { onChange = r; }

    public static boolean isValidName(String name) {
        return name != null && name.matches("[A-Za-z0-9_]{1,16}");
    }

    public boolean add(String name) {
        if (!isValidName(name) || names.putIfAbsent(name.toLowerCase(Locale.ROOT), name) != null) return false;
        onChange.run();
        return true;
    }

    public boolean remove(String name) {
        if (names.remove(name.toLowerCase(Locale.ROOT)) == null) return false;
        onChange.run();
        return true;
    }

    public boolean contains(String name) { return names.containsKey(name.toLowerCase(Locale.ROOT)); }
    public List<String> all() { return List.copyOf(names.values()); }
    public void clear() { names.clear(); }
}
