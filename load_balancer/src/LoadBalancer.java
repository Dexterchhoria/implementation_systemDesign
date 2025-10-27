/**
 * Load Balancer interface
 */
public interface LoadBalancer {
    /**
     * Get next server to handle request
     * @param clientId Client identifier (IP, user ID, etc.)
     * @return Selected server, or null if no healthy servers
     */
    Server getNextServer(String clientId);
    
    /**
     * Mark request as completed
     * @param server The server that handled the request
     */
    void releaseServer(Server server);
    
    /**
     * Get algorithm name
     * @return Name of the load balancing algorithm
     */
    String getAlgorithm();
}
