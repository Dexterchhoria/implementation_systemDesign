import java.io.*;
import java.time.Instant;

/**
 * Snapshot - Point-in-time state of an aggregate
 * Used to optimize event replay for aggregates with many events
 */
public class Snapshot implements Serializable {
    private final String aggregateId;
    private final long version;
    private final Instant timestamp;
    private final Object state;
    
    public Snapshot(String aggregateId, long version, Object state) {
        this.aggregateId = aggregateId;
        this.version = version;
        this.timestamp = Instant.now();
        this.state = state;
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
    
    public Object getState() {
        return state;
    }
    
    @Override
    public String toString() {
        return String.format("Snapshot[aggregate=%s, version=%d, time=%s]",
            aggregateId, version, timestamp);
    }
}
