import java.time.Instant;
import java.util.UUID;

/**
 * Base class for all events
 * Events are immutable facts that happened in the past
 */
public abstract class Event {
    private final String eventId;
    private final String aggregateId;
    private final long version;
    private final Instant timestamp;
    private final String eventType;
    
    public Event(String aggregateId, long version, String eventType) {
        this.eventId = UUID.randomUUID().toString();
        this.aggregateId = aggregateId;
        this.version = version;
        this.timestamp = Instant.now();
        this.eventType = eventType;
    }
    
    public String getEventId() {
        return eventId;
    }
    
    public String getAggregateId() {
        return aggregateId;
    }
    
    public long getVersion() {
        return version;
    }
    
    public Instant getTimestamp() {
        return timestamp;
    }
    
    public String getEventType() {
        return eventType;
    }
    
    @Override
    public String toString() {
        return String.format("%s[id=%s, aggregate=%s, version=%d, time=%s]",
            eventType, eventId.substring(0, 8), aggregateId, version, timestamp);
    }
}
