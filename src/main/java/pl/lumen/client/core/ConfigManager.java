package pl.lumen.client.core;

import com.google.gson.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * JSON persistence. {@code client.json} holds data shared by all profiles; every file in
 * {@code profiles/} holds module states, settings and keybinds.
 */
public final class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final long AUTOSAVE_DELAY_MS = 1500;

    private final Path dir;
    private final ModuleManager modules;
    private final Friends friends;
    private final Waypoints waypoints;
    private final Consumer<String> warn;
    private String profile = "default";
    private long dirtySince = -1;
    private boolean loading;
    private int menuKey = Keys.RIGHT_SHIFT;

    public ConfigManager(Path dir, ModuleManager modules, Friends friends, Waypoints waypoints, Consumer<String> warn) {
        this.dir = dir;
        this.modules = modules;
        this.friends = friends;
        this.waypoints = waypoints;
        this.warn = warn;
    }

    public String activeProfile() { return profile; }
    public int menuKey() { return menuKey; }
    public boolean loading() { return loading; }
    public void setMenuKey(int key) { menuKey = key; markDirty(); }

    public void markDirty() {
        if (!loading && dirtySince < 0) dirtySince = System.currentTimeMillis();
    }

    public boolean isDirty() { return dirtySince >= 0; }

    /** Call regularly; writes changes shortly after they happen. */
    public void tick() {
        if (dirtySince >= 0 && System.currentTimeMillis() - dirtySince >= AUTOSAVE_DELAY_MS) save();
    }

    public void loadAll() {
        loading = true;
        try {
            JsonObject client = read(dir.resolve("client.json"));
            if (client != null) loadClient(client);
        } finally {
            loading = false;
        }
        loadProfile(profile);
    }

    public void save() {
        dirtySince = -1;
        write(dir.resolve("client.json"), saveClient());
        write(profilePath(profile), saveProfileJson());
    }

    public static boolean isValidProfileName(String name) {
        return name != null && name.matches("[A-Za-z0-9][A-Za-z0-9 _-]{0,31}");
    }

    public List<String> profiles() {
        SortedSet<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        names.add(profile);
        Path folder = dir.resolve("profiles");
        if (Files.isDirectory(folder)) {
            try (Stream<Path> files = Files.list(folder)) {
                files.map(p -> p.getFileName().toString())
                        .filter(n -> n.endsWith(".json"))
                        .map(n -> n.substring(0, n.length() - 5))
                        .filter(ConfigManager::isValidProfileName)
                        .forEach(names::add);
            } catch (IOException e) {
                warn.accept("Cannot list profiles: " + e.getMessage());
            }
        }
        return new ArrayList<>(names);
    }

    /** Saves the current profile and creates a copy of it under a new name, then switches to it. */
    public boolean createProfile(String name) {
        if (!isValidProfileName(name) || Files.exists(profilePath(name))) return false;
        save();
        profile = name;
        save();
        return true;
    }

    public boolean switchProfile(String name) {
        if (!isValidProfileName(name) || !Files.exists(profilePath(name))) return false;
        save();
        loadProfile(name);
        save();
        return true;
    }

    public boolean deleteProfile(String name) {
        if (!isValidProfileName(name) || name.equalsIgnoreCase(profile)) return false;
        try {
            return Files.deleteIfExists(profilePath(name));
        } catch (IOException e) {
            warn.accept("Cannot delete profile " + name + ": " + e.getMessage());
            return false;
        }
    }

    public void resetProfile() {
        for (Module m : modules.all()) {
            modules.setEnabled(m, m.enabledByDefault());
            m.resetSettings();
        }
        markDirty();
    }

    private Path profilePath(String name) { return dir.resolve("profiles").resolve(name + ".json"); }

    private void loadProfile(String name) {
        profile = name;
        loading = true;
        try {
            JsonObject root = read(profilePath(name));
            JsonObject saved = root != null && root.has("modules") && root.get("modules").isJsonObject()
                    ? root.getAsJsonObject("modules") : new JsonObject();
            for (Module m : modules.all()) {
                modules.setEnabled(m, false);
                m.resetSettings();
                boolean enable = m.enabledByDefault();
                if (saved.has(m.id()) && saved.get(m.id()).isJsonObject()) {
                    JsonObject o = saved.getAsJsonObject(m.id());
                    try {
                        m.load(o);
                        if (o.has("enabled")) enable = o.get("enabled").getAsBoolean();
                    } catch (RuntimeException e) {
                        warn.accept("Bad settings for " + m.id() + ": " + e.getMessage());
                        m.resetSettings();
                    }
                }
                if (enable) modules.setEnabled(m, true);
            }
        } finally {
            loading = false;
        }
    }

    private JsonObject saveProfileJson() {
        JsonObject root = new JsonObject();
        root.addProperty("version", 1);
        JsonObject all = new JsonObject();
        modules.all().forEach(m -> all.add(m.id(), m.save()));
        root.add("modules", all);
        return root;
    }

    private JsonObject saveClient() {
        JsonObject o = new JsonObject();
        o.addProperty("profile", profile);
        o.addProperty("menuKey", menuKey);
        o.add("friends", GSON.toJsonTree(friends.all()));
        o.add("authorizedServers", GSON.toJsonTree(modules.gate().authorized()));
        o.add("waypoints", GSON.toJsonTree(waypoints.all()));
        return o;
    }

    private void loadClient(JsonObject o) {
        try {
            if (o.has("profile") && isValidProfileName(o.get("profile").getAsString())) profile = o.get("profile").getAsString();
            if (o.has("menuKey")) menuKey = o.get("menuKey").getAsInt();
            if (menuKey == Keys.NONE) menuKey = Keys.RIGHT_SHIFT;
            friends.clear();
            if (o.has("friends")) o.getAsJsonArray("friends").forEach(f -> friends.add(f.getAsString()));
            if (o.has("authorizedServers")) o.getAsJsonArray("authorizedServers").forEach(s -> modules.gate().authorize(s.getAsString()));
            if (o.has("waypoints")) {
                List<Waypoints.Waypoint> items = new ArrayList<>();
                for (JsonElement e : o.getAsJsonArray("waypoints")) {
                    Waypoints.Waypoint w = GSON.fromJson(e, Waypoints.Waypoint.class);
                    if (w != null && w.name() != null && w.world() != null && w.dimension() != null) items.add(w);
                }
                waypoints.replaceAll(items);
            }
        } catch (RuntimeException e) {
            warn.accept("client.json is partly invalid: " + e.getMessage());
        }
    }

    private JsonObject read(Path path) {
        if (!Files.exists(path)) return null;
        try {
            JsonElement e = JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8));
            if (e.isJsonObject()) return e.getAsJsonObject();
            throw new JsonParseException("not a JSON object");
        } catch (IOException | JsonParseException ex) {
            warn.accept("Cannot read " + path.getFileName() + ", keeping a .broken copy: " + ex.getMessage());
            try {
                Files.copy(path, path.resolveSibling(path.getFileName() + ".broken"), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ignored) {
                warn.accept("Could not back up " + path.getFileName());
            }
            return null;
        }
    }

    private void write(Path path, JsonObject json) {
        try {
            Files.createDirectories(path.getParent());
            Path tmp = path.resolveSibling(path.getFileName() + ".tmp");
            Files.writeString(tmp, GSON.toJson(json), StandardCharsets.UTF_8);
            try {
                Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            warn.accept("Cannot save " + path.getFileName() + ": " + e.getMessage());
        }
    }
}
