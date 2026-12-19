package pl.lumen.client.core;

import java.util.*;

public final class ModuleManager {
    public interface Listener {
        default void toggled(Module module, boolean enabled) {}
        default void blocked(Module module) {}
        default void failed(Module module, Throwable error) {}
        default void changed() {}
    }

    private final EventBus bus;
    private final SafetyGate gate;
    private final Map<String, Module> modules = new LinkedHashMap<>();
    private Listener listener = new Listener() {};

    public ModuleManager(EventBus bus, SafetyGate gate) {
        this.bus = bus;
        this.gate = gate;
    }

    public void setListener(Listener listener) { this.listener = listener; }
    public EventBus bus() { return bus; }
    public SafetyGate gate() { return gate; }

    public <M extends Module> M register(M module) {
        if (modules.putIfAbsent(module.id(), module) != null) {
            throw new IllegalStateException("Duplicate module id " + module.id());
        }
        module.manager = this;
        module.resetSettings();
        return module;
    }

    public Collection<Module> all() { return modules.values(); }
    public Module byId(String id) { return modules.get(id); }

    @SuppressWarnings("unchecked")
    public <M extends Module> M get(Class<M> type) {
        for (Module m : modules.values()) if (type.isInstance(m)) return (M) m;
        throw new NoSuchElementException(type.getName());
    }

    public List<Module> inCategory(Category category) {
        return modules.values().stream().filter(m -> m.category() == category).toList();
    }

    /** Case-insensitive search over name and description; name matches come first. */
    public List<Module> search(String query) {
        String q = query.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) return List.copyOf(modules.values());
        List<Module> byName = new ArrayList<>();
        List<Module> byText = new ArrayList<>();
        for (Module m : modules.values()) {
            if (m.name().toLowerCase(Locale.ROOT).contains(q)) byName.add(m);
            else if (m.description().toLowerCase(Locale.ROOT).contains(q)) byText.add(m);
        }
        byName.addAll(byText);
        return byName;
    }

    public boolean toggle(Module module) {
        return setEnabled(module, !module.enabled());
    }

    /** @return false if the safety gate refused to enable the module. */
    public boolean setEnabled(Module module, boolean enabled) {
        if (enabled && module.restricted() && gate.state() == SafetyGate.State.BLOCKED) {
            listener.blocked(module);
            return false;
        }
        if (module.isAction()) {
            if (enabled) {
                try {
                    module.run();
                } catch (RuntimeException | LinkageError e) {
                    listener.failed(module, e);
                }
            }
            return true;
        }
        if (module.enabled() == enabled) return true;
        module.setEnabledFlag(enabled);
        apply(module);
        listener.toggled(module, module.enabled());
        listener.changed();
        return true;
    }

    /** Deactivates every module without touching its enabled flag (used when the game closes). */
    public void shutdown() {
        for (Module m : modules.values()) {
            try {
                m.setActive(false);
            } catch (RuntimeException | LinkageError ignored) {
                // closing anyway
            }
        }
    }

    /** Re-evaluates which enabled modules may run. Call when the gate state changes. */
    public void refresh() {
        modules.values().forEach(this::apply);
    }

    private void apply(Module module) {
        boolean shouldRun = module.enabled() && (!module.restricted() || gate.allowsRestricted());
        try {
            module.setActive(shouldRun);
        } catch (RuntimeException | LinkageError e) {
            fail(module, e);
        }
    }

    /** Disables a module that threw, so one bug cannot spam errors or crash the game. */
    public void fail(Module module, Throwable error) {
        module.setEnabledFlag(false);
        try {
            module.setActive(false);
        } catch (RuntimeException | LinkageError suppressed) {
            error.addSuppressed(suppressed);
        }
        listener.failed(module, error);
        listener.changed();
    }

    void changed() { listener.changed(); }
}
