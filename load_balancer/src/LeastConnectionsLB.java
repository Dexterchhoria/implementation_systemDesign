import java.util.List;

/**
 * Least Connections Load Balancer
 * - Routes to server with fewest active connections
 * - Good for long-lived connections
 * - Adapts to real-time load
 */
public class LeastConnectionsLB implements LoadBalancer {
    private final List<Server> servers;
    
    public LeastConnectionsLB(List<Server> servers) {
        this.servers = servers;
    }
    
    @Override
    public synchronized Server getNextServer(String clientId) {
        if (servers.isEmpty()) {
            return null;
        }
        
        Server selected = null;
        int minConnections = Integer.MAX_VALUE;
        
        for (Server server : servers) {
            if (server.isHealthy() && server.getActiveConnections() < minConnections) {
                minConnections = server.getActiveConnections();
                selected = server;
            }
        }
        
        if (selected != null) {
            selected.incrementConnections();
        }
        
        return selected;
    }
    
    @Override
    public void releaseServer(Server server) {
        server.decrementConnections();
    }
    
    @Override
    public String getAlgorithm() {
        return "Least Connections";
    }
}
