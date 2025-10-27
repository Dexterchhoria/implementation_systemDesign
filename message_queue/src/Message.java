import java.util.UUID;

/**
 * Represents a message in the queue
 */
public class Message {
    private final String id;
    private final String payload;
    private final long timestamp;
    private int priority;
    private int retryCount;
    private boolean acknowledged;
    
    public Message(String payload) {
        this(payload, 0);
    }
    
    public Message(String payload, int priority) {
        this.id = UUID.randomUUID().toString();
        this.payload = payload;
        this.priority = priority;
        this.timestamp = System.currentTimeMillis();
        this.retryCount = 0;
        this.acknowledged = false;
    }
    
    public String getId() {
        return id;
    }
    
    public String getPayload() {
        return payload;
    }
    
    public long getTimestamp() {
        return timestamp;
    }
    
    public int getPriority() {
        return priority;
    }
    
    public void setPriority(int priority) {
        this.priority = priority;
    }
    
    public int getRetryCount() {
        return retryCount;
    }
    
    public void incrementRetryCount() {
        this.retryCount++;
    }
    
    public boolean isAcknowledged() {
        return acknowledged;
    }
    
    public void acknowledge() {
        this.acknowledged = true;
    }
    
    @Override
    public String toString() {
        return String.format("Message[id=%s, payload=%s, priority=%d, retries=%d]",
            id.substring(0, 8), payload, priority, retryCount);
    }
}
