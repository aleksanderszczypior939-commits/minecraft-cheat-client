package pl.lumen.client.core;

import com.google.gson.JsonObject;
import java.util.*;
import java.util.function.Consumer;

/**
 * Base class of every module. "enabled" is what the user asked for and is persisted;
 * "active" is whether the module is running now (the safety gate may suspend it).
 */
public abstract class Module {
    private final String id;
    private final String name;
    private final String description;
    private final Category category;
    private final boolean restricted;
    private final List<Setting<?>> settings = new ArrayList<>();
    private final List<EventBus.Subscription> subscriptions = new ArrayList<>();

    private boolean enabled;
    private boolean active;
    private int key = Keys.NONE;
    private boolean holdToActivate;
    ModuleManager manager;

    protected Module(String id, String name, String description, Category category, boolean restricted) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.category = category;
        this.restricted = restricted;
    }

    public String id() { return id; }
    public String name() { return name; }
    public String description() { return description; }
    public Category category() { return category; }
    /** True for modules that only run in single-player or on authorized private test servers. */
    public boolean restricted() { return restricted; }
    public boolean enabled() { return enabled; }
    public boolean active() { return active; }
    public int key() { return key; }
    public boolean holdToActivate() { return holdToActivate; }
    public List<Setting<?>> settings() { return Collections.unmodifiableList(settings); }

    public void setKey(int key) { this.key = key; changed(); }
    public void setHoldToActivate(boolean hold) { this.holdToActivate = hold; changed(); }

    protected <S extends Setting<?>> S add(S setting) {
        settings.add(setting);
        setting.onChange(this::changed);
        return setting;
    }

    public Setting<?> setting(String settingName) {
        for (Setting<?> s : settings) if (s.name().equals(settingName)) return s;
        return null;
    }

    /** Subscribes for as long as the module stays active. */
    protected <E> void listen(Class<E> type, Consumer<? super E> listener) {
        subscriptions.add(manager.bus().subscribe(type, listener));
    }

    /** Action modules open a screen or do something once instead of being switched on. */
    public boolean isAction() { return false; }
    public void run() {}

    protected void onEnable() {}
    protected void onDisable() {}

    /** Short text shown next to the name in the module list; empty for none. */
    public String suffix() { return ""; }

    void setEnabledFlag(boolean value) { enabled = value; }

    void setActive(boolean value) {
        if (value == active) return;
        active = value;
        if (value) {
            onEnable();
        } else {
            subscriptions.forEach(EventBus.Subscription::close);
            subscriptions.clear();
            onDisable();
        }
    }

    protected void changed() {
        if (manager != null) manager.changed();
    }

    public JsonObject save() {
        JsonObject o = new JsonObject();
        o.addProperty("enabled", enabled);
        o.addProperty("key", key);
        o.addProperty("hold", holdToActivate);
        JsonObject values = new JsonObject();
        settings.forEach(s -> values.add(s.name(), s.toJson()));
        o.add("settings", values);
        return o;
    }

    /** Restores key and settings. Enabled state is applied separately by the manager. */
    public void load(JsonObject o) {
        if (o.has("key") && o.get("key").isJsonPrimitive()) key = o.get("key").getAsInt();
        if (o.has("hold") && o.get("hold").isJsonPrimitive()) holdToActivate = o.get("hold").getAsBoolean();
        if (o.has("settings") && o.get("settings").isJsonObject()) {
            JsonObject values = o.getAsJsonObject("settings");
            for (Setting<?> s : settings) if (values.has(s.name())) s.fromJson(values.get(s.name()));
        }
    }

    /** Restores the factory state of everything except the enabled flag. */
    public void resetSettings() {
        key = defaultKey();
        holdToActivate = false;
        settings.forEach(Setting::reset);
    }

    public int defaultKey() { return Keys.NONE; }
    public boolean enabledByDefault() { return false; }
}
