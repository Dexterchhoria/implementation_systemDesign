import java.util.List;

/**
 * IP Hash Load Balancer
 * - Routes based on client IP hash
 * - Provides session persistence
 * - Same client always goes to same server
 */
public class IPHashLB implements LoadBalancer {
    private final List<Server> servers;
    
    public IPHashLB(List<Server> servers) {
        this.servers = servers;
    }
    
    @Override
    public Server getNextServer(String clientId) {
        if (servers.isEmpty()) {
            return null;
        }
        
        // Hash client ID to determine server
        int hash = Math.abs(clientId.hashCode());
        
        // Try to find healthy server starting from hash position
        int startIndex = hash % servers.size();
        
        for (int i = 0; i < servers.size(); i++) {
            int index = (startIndex + i) % servers.size();
            Server server = servers.get(index);
            
            if (server.isHealthy()) {
                server.incrementConnections();
                return server;
            }
        }
        
        return null; // No healthy servers
    }
    
    @Override
    public void releaseServer(Server server) {
        server.decrementConnections();
    }
    
    @Override
    public String getAlgorithm() {
        return "IP Hash";
    }
}
