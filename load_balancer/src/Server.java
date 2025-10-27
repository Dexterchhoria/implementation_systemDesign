/**
 * Represents a backend server
 */
public class Server {
    private final String id;
    private final String host;
    private final int port;
    private int activeConnections;
    private int weight;
    private boolean healthy;
    private long totalResponseTime;
    private int requestCount;
    
    public Server(String id, String host, int port) {
        this(id, host, port, 1);
    }
    
    public Server(String id, String host, int port, int weight) {
        this.id = id;
        this.host = host;
        this.port = port;
        this.weight = weight;
        this.activeConnections = 0;
        this.healthy = true;
        this.totalResponseTime = 0;
        this.requestCount = 0;
    }
    
    public synchronized void incrementConnections() {
        activeConnections++;
    }
    
    public synchronized void decrementConnections() {
        if (activeConnections > 0) {
            activeConnections--;
        }
    }
    
    public synchronized void recordResponse(long responseTime) {
        totalResponseTime += responseTime;
        requestCount++;
    }
    
    public synchronized double getAverageResponseTime() {
        return requestCount > 0 ? (double) totalResponseTime / requestCount : 0;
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
    
    public int getActiveConnections() {
        return activeConnections;
    }
    
    public int getWeight() {
        return weight;
    }
    
    public void setWeight(int weight) {
        this.weight = weight;
    }
    
    public boolean isHealthy() {
        return healthy;
    }
    
    public void setHealthy(boolean healthy) {
        this.healthy = healthy;
    }
    
    @Override
    public String toString() {
        return String.format("%s (%s:%d) [connections=%d, weight=%d, healthy=%s]",
            id, host, port, activeConnections, weight, healthy);
    }
}
