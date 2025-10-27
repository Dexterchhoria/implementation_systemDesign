import java.util.List;

/**
 * Weighted Round Robin Load Balancer
 * - Distributes requests based on server weights
 * - Higher weight = more requests
 * - Good for heterogeneous servers
 */
public class WeightedRoundRobinLB implements LoadBalancer {
    private final List<Server> servers;
    private int currentIndex;
    private int currentWeight;
    
    public WeightedRoundRobinLB(List<Server> servers) {
        this.servers = servers;
        this.currentIndex = 0;
        this.currentWeight = 0;
    }
    
    @Override
    public synchronized Server getNextServer(String clientId) {
        if (servers.isEmpty()) {
            return null;
        }
        
        int maxWeight = getMaxWeight();
        int gcd = getGCD();
        
        while (true) {
            currentIndex = (currentIndex + 1) % servers.size();
            
            if (currentIndex == 0) {
                currentWeight = currentWeight - gcd;
                if (currentWeight <= 0) {
                    currentWeight = maxWeight;
                }
            }
            
            Server server = servers.get(currentIndex);
            if (server.getWeight() >= currentWeight && server.isHealthy()) {
                server.incrementConnections();
                return server;
            }
        }
    }
    
    @Override
    public void releaseServer(Server server) {
        server.decrementConnections();
    }
    
    @Override
    public String getAlgorithm() {
        return "Weighted Round Robin";
    }
    
    private int getMaxWeight() {
        return servers.stream()
            .mapToInt(Server::getWeight)
            .max()
            .orElse(1);
    }
    
    private int getGCD() {
        int result = servers.get(0).getWeight();
        for (int i = 1; i < servers.size(); i++) {
            result = gcd(result, servers.get(i).getWeight());
        }
        return result;
    }
    
    private int gcd(int a, int b) {
        return b == 0 ? a : gcd(b, a % b);
    }
}
