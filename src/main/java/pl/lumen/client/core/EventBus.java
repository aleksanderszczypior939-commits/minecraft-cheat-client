package pl.lumen.client.core;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** Minimal synchronous event bus. One failing listener never stops the others. */
public final class EventBus {
    /** Handle returned by {@link #subscribe}; closing it removes the listener. */
    public interface Subscription extends AutoCloseable {
        @Override void close();
    }

    private final Map<Class<?>, CopyOnWriteArrayList<Consumer<Object>>> listeners = new HashMap<>();
    private final BiConsumer<Object, Throwable> errorHandler;

    public EventBus(BiConsumer<Object, Throwable> errorHandler) {
        this.errorHandler = errorHandler;
    }

    @SuppressWarnings("unchecked")
    public <E> Subscription subscribe(Class<E> type, Consumer<? super E> listener) {
        Consumer<Object> wrapped = event -> listener.accept((E) event);
        CopyOnWriteArrayList<Consumer<Object>> list = listeners.computeIfAbsent(type, k -> new CopyOnWriteArrayList<>());
        list.add(wrapped);
        return () -> list.remove(wrapped);
    }

    public <E> E post(E event) {
        List<Consumer<Object>> list = listeners.get(event.getClass());
        if (list == null) return event;
        for (Consumer<Object> listener : list) {
            try {
                listener.accept(event);
            } catch (RuntimeException | LinkageError e) {
                errorHandler.accept(event, e);
            }
        }
        return event;
    }

    public int listenerCount(Class<?> type) {
        List<?> list = listeners.get(type);
        return list == null ? 0 : list.size();
    }
}
