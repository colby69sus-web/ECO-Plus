package dev.ecoplus.extras;

import java.time.Instant;
import java.util.UUID;

/** Local reminder/task entry. It never sends commands to the server. */
public record TodoItem(UUID id, String title, Instant createdAt, Instant dueAt,
                       Repeat repeat, boolean completed) {
    public enum Repeat { NONE, DAILY, HOURLY }

    public TodoItem {
        if (id == null) id = UUID.randomUUID();
        if (title == null || title.isBlank()) throw new IllegalArgumentException("Task title is required.");
        title = title.trim();
        if (title.length() > 120) throw new IllegalArgumentException("Task title is too long.");
        if (createdAt == null) createdAt = Instant.now();
        if (repeat == null) repeat = Repeat.NONE;
    }

    public TodoItem complete() {
        return new TodoItem(id, title, createdAt, dueAt, repeat, true);
    }

    public boolean isDue(Instant now) {
        return !completed && dueAt != null && !dueAt.isAfter(now);
    }
}
