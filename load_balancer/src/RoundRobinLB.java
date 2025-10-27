import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Round Robin Load Balancer
 * - Distributes requests sequentially
 * - Simple and fair
 * - O(1) time complexity
 */
public class RoundRobinLB implements LoadBalancer {
    private final List<Server> servers;
    private final AtomicInteger currentIndex;
    
    public RoundRobinLB(List<Server> servers) {
        this.servers = servers;
        this.currentIndex = new AtomicInteger(0);
    }
    
    @Override
    public Server getNextServer(String clientId) {
        if (servers.isEmpty()) {
            return null;
        }
        
        // Try to find a healthy server
        int attempts = 0;
        while (attempts < servers.size()) {
            int index = currentIndex.getAndIncrement() % servers.size();
            Server server = servers.get(index);
            
            if (server.isHealthy()) {
                server.incrementConnections();
                return server;
            }
            
            attempts++;
        }
        
        return null; // No healthy servers
    }
    
    @Override
    public void releaseServer(Server server) {
        server.decrementConnections();
    }
    
    @Override
    public String getAlgorithm() {
        return "Round Robin";
    }
}
