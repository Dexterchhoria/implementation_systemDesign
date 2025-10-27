import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Node in a gossip protocol network
 * Represents a single server/instance
 */
public class Node {
    private final String id;
    private final String address;
    private final int port;
    private NodeState state;
    private long heartbeat;
    private long lastUpdateTime;
    private final Map<String, String> metadata;
    
    public Node(String id, String address, int port) {
        this.id = id;
        this.address = address;
        this.port = port;
        this.state = NodeState.ALIVE;
        this.heartbeat = 0;
        this.lastUpdateTime = System.currentTimeMillis();
        this.metadata = new ConcurrentHashMap<>();
    }
    
    public void incrementHeartbeat() {
        this.heartbeat++;
        this.lastUpdateTime = System.currentTimeMillis();
    }
    
    public void updateState(NodeState newState) {
        this.state = newState;
        this.lastUpdateTime = System.currentTimeMillis();
    }
    
    public void setMetadata(String key, String value) {
        metadata.put(key, value);
        this.lastUpdateTime = System.currentTimeMillis();
    }
    
    public String getId() {
        return id;
    }
    
    public String getAddress() {
        return address;
    }
    
    public int getPort() {
        return port;
    }
    
    public NodeState getState() {
        return state;
    }
    
    public long getHeartbeat() {
        return heartbeat;
    }
    
    public long getLastUpdateTime() {
        return lastUpdateTime;
    }
    
    public Map<String, String> getMetadata() {
        return new HashMap<>(metadata);
    }
    
    public void setState(NodeState state) {
        this.state = state;
    }
    
    public void setHeartbeat(long heartbeat) {
        this.heartbeat = heartbeat;
        this.lastUpdateTime = System.currentTimeMillis();
    }
    
    @Override
    public String toString() {
        return String.format("Node[id=%s, addr=%s:%d, state=%s, heartbeat=%d]",
            id, address, port, state, heartbeat);
    }
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Node node = (Node) o;
        return id.equals(node.id);
    }
    
    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
