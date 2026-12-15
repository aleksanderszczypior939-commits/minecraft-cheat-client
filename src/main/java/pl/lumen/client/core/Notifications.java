package pl.lumen.client.core;

import java.util.*;

public final class Notifications {
    public enum Kind { INFO, ON, OFF, WARNING, ERROR }

    public record Note(String title, String message, Kind kind, long created, long durationMs) {
        public boolean expired(long now) { return now - created >= durationMs; }
    }

    private static final int MAX = 5;
    private final Deque<Note> notes = new ArrayDeque<>();

    public void push(String title, String message, Kind kind, long now, long durationMs) {
        notes.removeIf(n -> n.title().equals(title));
        notes.addLast(new Note(title, message, kind, now, durationMs));
        while (notes.size() > MAX) notes.removeFirst();
    }

    public List<Note> visible(long now) {
        notes.removeIf(n -> n.expired(now));
        return new ArrayList<>(notes);
    }
}
