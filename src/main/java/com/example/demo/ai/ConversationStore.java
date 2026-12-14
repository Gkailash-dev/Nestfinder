package com.example.demo.ai;

import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory, per-instance conversation state (lost on restart). IDs are random UUIDs.
 * A conversation is only returned to the principal that created it; anyone else gets "not found".
 */
@Component
public class ConversationStore {
    static final int MAX_CONVERSATIONS = 10_000;
    private static final Duration TTL = Duration.ofMinutes(30);

    private record Entry(String owner, PropertySearchCriteria criteria, Instant touched) {}

    private final Map<String, Entry> map = new ConcurrentHashMap<>();

    public String create(String owner, PropertySearchCriteria criteria) {
        evict();
        if (map.size() >= MAX_CONVERSATIONS) {
            throw new AiException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE, "Too many active conversations. Try again later.");
        }
        String id = UUID.randomUUID().toString();
        map.put(id, new Entry(owner, criteria.copy(), Instant.now()));
        return id;
    }

    public Optional<PropertySearchCriteria> find(String id, String owner) {
        Entry e = map.get(id);
        if (e == null || !e.owner().equals(owner) || e.touched().isBefore(Instant.now().minus(TTL))) return Optional.empty();
        return Optional.of(e.criteria().copy());
    }

    public void update(String id, String owner, PropertySearchCriteria criteria) {
        map.computeIfPresent(id, (k, e) -> e.owner().equals(owner) ? new Entry(owner, criteria.copy(), Instant.now()) : e);
    }

    private void evict() {
        Instant cutoff = Instant.now().minus(TTL);
        map.entrySet().removeIf(en -> en.getValue().touched().isBefore(cutoff));
    }
}
