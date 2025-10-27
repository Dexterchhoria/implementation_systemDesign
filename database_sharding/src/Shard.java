import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

/**
 * Represents a single database shard
 */
public class Shard {
    private final String id;
    private final String host;
    private final int port;
    private final Map<String, String> data;
    private boolean healthy;
    private int queryCount;
    
    public Shard(String id, String host, int port) {
        this.id = id;
        this.host = host;
        this.port = port;
        this.data = new ConcurrentHashMap<>();
        this.healthy = true;
        this.queryCount = 0;
    }
    
    public void put(String key, String value) {
        data.put(key, value);
        queryCount++;
    }
    
    public String get(String key) {
        queryCount++;
        return data.get(key);
    }
    
    public boolean contains(String key) {
        return data.containsKey(key);
    }
    
    public int size() {
        return data.size();
    }
    
    public String getId() {
        return id;
    }
    
    public String getHost() {
        return host;
    }
    
    public int getPort() {
        return port;
    }
    
    public boolean isHealthy() {
        return healthy;
    }
    
    public void setHealthy(boolean healthy) {
        this.healthy = healthy;
    }
    
    public int getQueryCount() {
        return queryCount;
    }
    
    public Map<String, String> getAllData() {
        return new ConcurrentHashMap<>(data);
    }
    
    @Override
    public String toString() {
        return String.format("Shard[id=%s, host=%s:%d, size=%d, queries=%d]",
            id, host, port, data.size(), queryCount);
    }
}
