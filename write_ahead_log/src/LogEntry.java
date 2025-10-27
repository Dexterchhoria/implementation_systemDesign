import java.io.Serializable;
import java.time.Instant;

/**
 * Log Entry - Represents a single operation in the WAL
 * Must be written to disk BEFORE applying to data
 */
public class LogEntry implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private final long sequenceNumber;
    private final String operation;
    private final String key;
    private final String value;
    private final Instant timestamp;
    private final long checksum;
    
    public LogEntry(long sequenceNumber, String operation, String key, String value) {
        this.sequenceNumber = sequenceNumber;
        this.operation = operation;
        this.key = key;
        this.value = value;
        this.timestamp = Instant.now();
        this.checksum = calculateChecksum();
    }
    
    private long calculateChecksum() {
        String data = sequenceNumber + operation + key + (value != null ? value : "");
        return data.hashCode();
    }
    
    public boolean isValid() {
        return calculateChecksum() == checksum;
    }
    
    public long getSequenceNumber() {
        return sequenceNumber;
    }
    
    public String getOperation() {
        return operation;
    }
    
    public String getKey() {
        return key;
    }
    
    public String getValue() {
        return value;
    }
    
    public Instant getTimestamp() {
        return timestamp;
    }
    
    public long getChecksum() {
        return checksum;
    }
    
    @Override
    public String toString() {
        return String.format("LogEntry[seq=%d, op=%s, key=%s, value=%s, time=%s]",
            sequenceNumber, operation, key, value, timestamp);
    }
}
