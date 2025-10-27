import java.util.Arrays;
import java.util.List;
import java.util.Random;

public class LoadBalancerDemo {
    
    public static void main(String[] args) {
        System.out.println("=".repeat(60));
        System.out.println("LOAD BALANCER DEMONSTRATION");
        System.out.println("=".repeat(60));
        
        testRoundRobin();
        testWeightedRoundRobin();
        testLeastConnections();
        testIPHash();
        testHealthCheck();
    }
    
    private static void testRoundRobin() {
        System.out.println("\n1. ROUND ROBIN");
        System.out.println("-".repeat(60));
        
        List<Server> servers = Arrays.asList(
            new Server("S1", "192.168.1.1", 8080),
            new Server("S2", "192.168.1.2", 8080),
            new Server("S3", "192.168.1.3", 8080)
        );
        
        LoadBalancer lb = new RoundRobinLB(servers);
        
        System.out.println("Servers: S1, S2, S3");
        System.out.println("\nDistributing 6 requests:");
        
        for (int i = 1; i <= 6; i++) {
            Server server = lb.getNextServer("client-" + i);
            System.out.println("Request " + i + " → " + server.getId());
            lb.releaseServer(server);
        }
        
        System.out.println("\nResult: Even distribution (2 requests per server)");
    }
    
    private static void testWeightedRoundRobin() {
        System.out.println("\n\n2. WEIGHTED ROUND ROBIN");
        System.out.println("-".repeat(60));
        
        List<Server> servers = Arrays.asList(
            new Server("S1", "192.168.1.1", 8080, 3), // Powerful
            new Server("S2", "192.168.1.2", 8080, 2), // Medium
            new Server("S3", "192.168.1.3", 8080, 1)  // Weak
        );
        
        LoadBalancer lb = new WeightedRoundRobinLB(servers);
        
        System.out.println("Servers: S1(weight=3), S2(weight=2), S3(weight=1)");
        System.out.println("\nDistributing 12 requests:");
        
        int[] counts = new int[3];
        for (int i = 1; i <= 12; i++) {
            Server server = lb.getNextServer("client-" + i);
            System.out.print(server.getId() + " ");
            
            if (server.getId().equals("S1")) counts[0]++;
            else if (server.getId().equals("S2")) counts[1]++;
            else counts[2]++;
            
            lb.releaseServer(server);
        }
        
        System.out.println("\n\nDistribution:");
        System.out.println("S1: " + counts[0] + " requests (50%)");
        System.out.println("S2: " + counts[1] + " requests (33%)");
        System.out.println("S3: " + counts[2] + " requests (17%)");
        System.out.println("\nResult: Proportional to weights (3:2:1 ratio)");
    }
    
    private static void testLeastConnections() {
        System.out.println("\n\n3. LEAST CONNECTIONS");
        System.out.println("-".repeat(60));
        
        List<Server> servers = Arrays.asList(
            new Server("S1", "192.168.1.1", 8080),
            new Server("S2", "192.168.1.2", 8080),
            new Server("S3", "192.168.1.3", 8080)
        );
        
        LoadBalancer lb = new LeastConnectionsLB(servers);
        
        System.out.println("Servers: S1, S2, S3");
        System.out.println("\nSimulating long-lived connections:");
        
        // Simulate some long-running requests
        Server s1 = lb.getNextServer("client-1");
        System.out.println("Request 1 → " + s1.getId() + " (still active)");
        
        Server s2 = lb.getNextServer("client-2");
        System.out.println("Request 2 → " + s2.getId() + " (still active)");
        
        Server s3 = lb.getNextServer("client-3");
        System.out.println("Request 3 → " + s3.getId() + " (still active)");
        
        System.out.println("\nCurrent connections: S1=1, S2=1, S3=1");
        
        // New request should go to any (all have 1 connection)
        Server s4 = lb.getNextServer("client-4");
        System.out.println("Request 4 → " + s4.getId() + " (goes to first with min connections)");
        
        System.out.println("\nCurrent connections: " + 
            "S1=" + servers.get(0).getActiveConnections() + ", " +
            "S2=" + servers.get(1).getActiveConnections() + ", " +
            "S3=" + servers.get(2).getActiveConnections());
        
        // Release one connection
        lb.releaseServer(s2);
        System.out.println("\nRequest 2 completed, S2 released");
        
        Server s5 = lb.getNextServer("client-5");
        System.out.println("Request 5 → " + s5.getId() + " (goes to S2 with 0 connections)");
        
        System.out.println("\nResult: Routes to server with fewest connections");
    }
    
    private static void testIPHash() {
        System.out.println("\n\n4. IP HASH (Session Persistence)");
        System.out.println("-".repeat(60));
        
        List<Server> servers = Arrays.asList(
            new Server("S1", "192.168.1.1", 8080),
            new Server("S2", "192.168.1.2", 8080),
            new Server("S3", "192.168.1.3", 8080)
        );
        
        LoadBalancer lb = new IPHashLB(servers);
        
        System.out.println("Servers: S1, S2, S3");
        System.out.println("\nTesting session persistence:");
        
        String client1 = "192.168.100.10";
        String client2 = "192.168.100.20";
        
        System.out.println("\nClient " + client1 + ":");
        for (int i = 1; i <= 3; i++) {
            Server server = lb.getNextServer(client1);
            System.out.println("  Request " + i + " → " + server.getId());
            lb.releaseServer(server);
        }
        
        System.out.println("\nClient " + client2 + ":");
        for (int i = 1; i <= 3; i++) {
            Server server = lb.getNextServer(client2);
            System.out.println("  Request " + i + " → " + server.getId());
            lb.releaseServer(server);
        }
        
        System.out.println("\nResult: Same client always routes to same server");
        System.out.println("Use case: Shopping cart, user sessions");
    }
    
    private static void testHealthCheck() {
        System.out.println("\n\n5. HEALTH CHECK & FAILOVER");
        System.out.println("-".repeat(60));
        
        List<Server> servers = Arrays.asList(
            new Server("S1", "192.168.1.1", 8080),
            new Server("S2", "192.168.1.2", 8080),
            new Server("S3", "192.168.1.3", 8080)
        );
        
        LoadBalancer lb = new RoundRobinLB(servers);
        
        System.out.println("Servers: S1, S2, S3 (all healthy)");
        System.out.println("\nDistributing 3 requests:");
        
        for (int i = 1; i <= 3; i++) {
            Server server = lb.getNextServer("client-" + i);
            System.out.println("Request " + i + " → " + server.getId());
            lb.releaseServer(server);
        }
        
        // Mark S2 as unhealthy
        servers.get(1).setHealthy(false);
        System.out.println("\n⚠️  S2 marked unhealthy (failed health check)");
        
        System.out.println("\nDistributing 4 more requests:");
        for (int i = 4; i <= 7; i++) {
            Server server = lb.getNextServer("client-" + i);
            System.out.println("Request " + i + " → " + server.getId() + 
                " (S2 skipped)");
            lb.releaseServer(server);
        }
        
        // Recover S2
        servers.get(1).setHealthy(true);
        System.out.println("\n✓ S2 recovered (health check passed)");
        
        System.out.println("\nDistributing 3 more requests:");
        for (int i = 8; i <= 10; i++) {
            Server server = lb.getNextServer("client-" + i);
            System.out.println("Request " + i + " → " + server.getId() + 
                " (S2 back in rotation)");
            lb.releaseServer(server);
        }
        
        System.out.println("\nResult: Automatic failover to healthy servers");
    }
}
