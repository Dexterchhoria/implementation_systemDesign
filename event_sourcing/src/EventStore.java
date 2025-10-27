import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Event Store - Append-only log of events
 * Core of event sourcing pattern
 */
public class EventStore {
    private final Map<String, List<Event>> eventsByAggregate;
    private final List<Event> allEvents;
    private long totalEvents;
    
    public EventStore() {
        this.eventsByAggregate = new ConcurrentHashMap<>();
        this.allEvents = Collections.synchronizedList(new ArrayList<>());
        this.totalEvents = 0;
    }
    
    /**
     * Append event to store (immutable, append-only)
     */
    public void append(Event event) {
        // Validate version (optimistic concurrency control)
        List<Event> existingEvents = eventsByAggregate.getOrDefault(
            event.getAggregateId(), new ArrayList<>());
        
        if (!existingEvents.isEmpty()) {
            long lastVersion = existingEvents.get(existingEvents.size() - 1).getVersion();
            if (event.getVersion() != lastVersion + 1) {
                throw new ConcurrencyException(
                    "Version conflict: expected " + (lastVersion + 1) + 
                    " but got " + event.getVersion());
            }
        }
        
        // Append event
        eventsByAggregate.computeIfAbsent(event.getAggregateId(), 
            k -> Collections.synchronizedList(new ArrayList<>())).add(event);
        allEvents.add(event);
        totalEvents++;
        
        System.out.println("[Event Store] Appended: " + event);
    }
    
    /**
     * Get all events for an aggregate (for replay)
     */
    public List<Event> getEvents(String aggregateId) {
        return new ArrayList<>(eventsByAggregate.getOrDefault(aggregateId, new ArrayList<>()));
    }
    
    /**
     * Get events from specific version (for incremental replay)
     */
    public List<Event> getEventsFromVersion(String aggregateId, long fromVersion) {
        return eventsByAggregate.getOrDefault(aggregateId, new ArrayList<>())
            .stream()
            .filter(e -> e.getVersion() >= fromVersion)
            .collect(Collectors.toList());
    }
    
    /**
     * Get all events (for projections)
     */
    public List<Event> getAllEvents() {
        return new ArrayList<>(allEvents);
    }
    
    /**
     * Get events by type (for specific projections)
     */
    public List<Event> getEventsByType(String eventType) {
        return allEvents.stream()
            .filter(e -> e.getEventType().equals(eventType))
            .collect(Collectors.toList());
    }
    
    /**
     * Get current version of aggregate
     */
    public long getCurrentVersion(String aggregateId) {
        List<Event> events = eventsByAggregate.get(aggregateId);
        if (events == null || events.isEmpty()) {
            return 0;
        }
        return events.get(events.size() - 1).getVersion();
    }
    
    /**
     * Get statistics
     */
    public void printStats() {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("EVENT STORE STATISTICS");
        System.out.println("=".repeat(60));
        System.out.println("Total Events: " + totalEvents);
        System.out.println("Total Aggregates: " + eventsByAggregate.size());
        System.out.println("Average Events per Aggregate: " + 
            (eventsByAggregate.isEmpty() ? 0 : totalEvents / eventsByAggregate.size()));
        System.out.println("=".repeat(60));
    }
    
    public static class ConcurrencyException extends RuntimeException {
        public ConcurrencyException(String message) {
            super(message);
        }
    }
}
