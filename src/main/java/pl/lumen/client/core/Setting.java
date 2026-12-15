package pl.lumen.client.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/** A single configurable value. Invalid input (bad config files) is ignored, never thrown. */
public abstract class Setting<T> {
    private final String name;
    private final String description;
    private final T defaultValue;
    private T value;
    private BooleanSupplier visible = () -> true;
    private final List<Runnable> listeners = new ArrayList<>();

    protected Setting(String name, String description, T defaultValue) {
        this.name = name;
        this.description = description;
        this.defaultValue = defaultValue;
        this.value = defaultValue;
    }

    public String name() { return name; }
    public String description() { return description; }
    public T get() { return value; }
    public T defaultValue() { return defaultValue; }
    public boolean isVisible() { return visible.getAsBoolean(); }

    public void set(T newValue) {
        if (newValue == null) return;
        T clean = sanitize(newValue);
        if (clean.equals(value)) return;
        value = clean;
        listeners.forEach(Runnable::run);
    }

    public void reset() { set(defaultValue); }

    public void onChange(Runnable listener) { listeners.add(listener); }

    @SuppressWarnings("unchecked")
    public <S extends Setting<T>> S visibleWhen(BooleanSupplier condition) {
        visible = condition;
        return (S) this;
    }

    protected T sanitize(T v) { return v; }

    public abstract JsonElement toJson();
    public abstract void fromJson(JsonElement json);

    public static final class Bool extends Setting<Boolean> {
        public Bool(String name, String description, boolean def) { super(name, description, def); }
        public void toggle() { set(!get()); }
        @Override public JsonElement toJson() { return new JsonPrimitive(get()); }
        @Override public void fromJson(JsonElement j) {
            if (j.isJsonPrimitive() && j.getAsJsonPrimitive().isBoolean()) set(j.getAsBoolean());
        }
    }

    public static final class Number extends Setting<Double> {
        private final double min, max, step;
        public Number(String name, String description, double def, double min, double max, double step) {
            super(name, description, def);
            this.min = min;
            this.max = max;
            this.step = step;
        }
        public double min() { return min; }
        public double max() { return max; }
        public double step() { return step; }
        public int asInt() { return (int) Math.round(get()); }
        public float asFloat() { return get().floatValue(); }
        /** Position of the value inside the range, 0..1. */
        public double fraction() { return (get() - min) / (max - min); }
        public void setFraction(double f) { set(min + (max - min) * Math.max(0, Math.min(1, f))); }
        public String display() {
            return step >= 1 ? Integer.toString(asInt()) : String.format(java.util.Locale.ROOT, step >= 0.1 ? "%.1f" : "%.2f", get());
        }
        @Override protected Double sanitize(Double v) {
            if (v.isNaN()) return get();
            double snapped = min + Math.round((v - min) / step) * step;
            double clamped = Math.max(min, Math.min(max, snapped));
            return Math.round(clamped * 10000d) / 10000d;
        }
        @Override public JsonElement toJson() { return new JsonPrimitive(get()); }
        @Override public void fromJson(JsonElement j) {
            if (j.isJsonPrimitive() && j.getAsJsonPrimitive().isNumber()) set(j.getAsDouble());
        }
    }

    public static final class Mode extends Setting<String> {
        private final List<String> options;
        public Mode(String name, String description, String def, String... options) {
            super(name, description, def);
            this.options = List.of(options);
            if (!this.options.contains(def)) throw new IllegalArgumentException(def + " is not an option of " + name);
        }
        public List<String> options() { return options; }
        public boolean is(String option) { return get().equals(option); }
        @Override protected String sanitize(String v) { return options.contains(v) ? v : get(); }
        @Override public JsonElement toJson() { return new JsonPrimitive(get()); }
        @Override public void fromJson(JsonElement j) { if (j.isJsonPrimitive()) set(j.getAsString()); }
    }

    /** ARGB colour. */
    public static final class Color extends Setting<Integer> {
        public Color(String name, String description, int def) { super(name, description, def); }
        @Override public JsonElement toJson() { return new JsonPrimitive(String.format("#%08X", get())); }
        @Override public void fromJson(JsonElement j) {
            if (!j.isJsonPrimitive()) return;
            String s = j.getAsString();
            if (s.matches("#[0-9a-fA-F]{8}")) set((int) Long.parseLong(s.substring(1), 16));
        }
    }

    public static final class Text extends Setting<String> {
        private final int maxLength;
        public Text(String name, String description, String def, int maxLength) {
            super(name, description, def);
            this.maxLength = maxLength;
        }
        public int maxLength() { return maxLength; }
        @Override protected String sanitize(String v) { return v.length() > maxLength ? v.substring(0, maxLength) : v; }
        @Override public JsonElement toJson() { return new JsonPrimitive(get()); }
        @Override public void fromJson(JsonElement j) { if (j.isJsonPrimitive()) set(j.getAsString()); }
    }
}
