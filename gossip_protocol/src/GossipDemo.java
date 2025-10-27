/**
 * Gossip Protocol Demonstration
 */
public class GossipDemo {
    
    public static void main(String[] args) throws InterruptedException {
        System.out.println("=".repeat(70));
        System.out.println("GOSSIP PROTOCOL DEMONSTRATION");
        System.out.println("=".repeat(70));
        
        testBasicGossip();
        testNodeDiscovery();
        testFailureDetection();
        testEventualConsistency();
    }
    
    private static void testBasicGossip() throws InterruptedException {
        System.out.println("\n1. BASIC GOSSIP PROTOCOL");
        System.out.println("-".repeat(70));
        
        // Create 3 nodes
        Node node1 = new Node("node-1", "192.168.1.1", 8001);
        Node node2 = new Node("node-2", "192.168.1.2", 8002);
        Node node3 = new Node("node-3", "192.168.1.3", 8003);
        
        // Create gossip protocols
        GossipProtocol gossip1 = new GossipProtocol(node1, 1000, 2, 5000);
        GossipProtocol gossip2 = new GossipProtocol(node2, 1000, 2, 5000);
        GossipProtocol gossip3 = new GossipProtocol(node3, 1000, 2, 5000);
        
        // Bootstrap: each node knows about others
        gossip1.addNode(node2);
        gossip1.addNode(node3);
        
        gossip2.addNode(node1);
        gossip2.addNode(node3);
        
        gossip3.addNode(node1);
        gossip3.addNode(node2);
        
        System.out.println("\nStarting gossip protocol...");
        gossip1.start();
        gossip2.start();
        gossip3.start();
        
        // Let them gossip
        Thread.sleep(3000);
        
        System.out.println("\nMembership after gossip:");
        gossip1.printMembership();
        
        // Cleanup
        gossip1.stop();
        gossip2.stop();
        gossip3.stop();
        
        System.out.println("\nKey Concept:");
        System.out.println("  • Nodes periodically exchange membership information");
        System.out.println("  • Information spreads exponentially (epidemic)");
        System.out.println("  • No central coordinator needed");
    }
    
    private static void testNodeDiscovery() throws InterruptedException {
        System.out.println("\n\n2. NODE DISCOVERY");
        System.out.println("-".repeat(70));
        
        // Create initial cluster
        Node node1 = new Node("node-1", "192.168.1.1", 8001);
        Node node2 = new Node("node-2", "192.168.1.2", 8002);
        
        GossipProtocol gossip1 = new GossipProtocol(node1, 500, 2, 5000);
        GossipProtocol gossip2 = new GossipProtocol(node2, 500, 2, 5000);
        
        gossip1.addNode(node2);
        gossip2.addNode(node1);
        
        gossip1.start();
        gossip2.start();
        
        System.out.println("\nInitial cluster: node-1, node-2");
        Thread.sleep(1000);
        
        // Add new node
        System.out.println("\n--- Adding node-3 to cluster ---");
        Node node3 = new Node("node-3", "192.168.1.3", 8003);
        GossipProtocol gossip3 = new GossipProtocol(node3, 500, 2, 5000);
        
        // Node 3 only knows about node 1 (seed node)
        gossip3.addNode(node1);
        gossip3.start();
        
        // Wait for gossip to spread
        Thread.sleep(2000);
        
        System.out.println("\nNode-3 discovers entire cluster:");
        gossip3.printMembership();
        
        System.out.println("\nNode-1 discovers node-3:");
        gossip1.printMembership();
        
        // Cleanup
        gossip1.stop();
        gossip2.stop();
        gossip3.stop();
        
        System.out.println("\nBenefit:");
        System.out.println("  • New nodes automatically discovered");
        System.out.println("  • Only need to know one seed node");
        System.out.println("  • Information spreads through gossip");
    }
    
    private static void testFailureDetection() throws InterruptedException {
        System.out.println("\n\n3. FAILURE DETECTION");
        System.out.println("-".repeat(70));
        
        // Create cluster
        Node node1 = new Node("node-1", "192.168.1.1", 8001);
        Node node2 = new Node("node-2", "192.168.1.2", 8002);
        Node node3 = new Node("node-3", "192.168.1.3", 8003);
        
        GossipProtocol gossip1 = new GossipProtocol(node1, 500, 2, 2000);
        GossipProtocol gossip2 = new GossipProtocol(node2, 500, 2, 2000);
        GossipProtocol gossip3 = new GossipProtocol(node3, 500, 2, 2000);
        
        // Bootstrap
        gossip1.addNode(node2);
        gossip1.addNode(node3);
        gossip2.addNode(node1);
        gossip2.addNode(node3);
        gossip3.addNode(node1);
        gossip3.addNode(node2);
        
        System.out.println("\nStarting cluster with 3 nodes...");
        gossip1.start();
        gossip2.start();
        gossip3.start();
        
        Thread.sleep(2000);
        
        System.out.println("\n--- Simulating node-2 failure ---");
        gossip2.simulateFailure();
        
        // Wait for failure detection
        Thread.sleep(3000);
        
        System.out.println("\nNode-1 detects failure:");
        gossip1.printMembership();
        
        System.out.println("\nNode-3 detects failure:");
        gossip3.printMembership();
        
        // Cleanup
        gossip1.stop();
        gossip3.stop();
        
        System.out.println("\nFailure Detection Process:");
        System.out.println("  1. Node stops sending heartbeats");
        System.out.println("  2. Other nodes notice missing updates");
        System.out.println("  3. Node marked as SUSPECTED");
        System.out.println("  4. After timeout, marked as DEAD");
        System.out.println("  5. Information spreads via gossip");
    }
    
    private static void testEventualConsistency() throws InterruptedException {
        System.out.println("\n\n4. EVENTUAL CONSISTENCY");
        System.out.println("-".repeat(70));
        
        // Create 5 nodes
        Node[] nodes = new Node[5];
        GossipProtocol[] gossips = new GossipProtocol[5];
        
        for (int i = 0; i < 5; i++) {
            nodes[i] = new Node("node-" + (i + 1), "192.168.1." + (i + 1), 8001 + i);
            gossips[i] = new GossipProtocol(nodes[i], 500, 2, 5000);
        }
        
        // Bootstrap: each node knows about 2 neighbors
        for (int i = 0; i < 5; i++) {
            gossips[i].addNode(nodes[(i + 1) % 5]);
            gossips[i].addNode(nodes[(i + 2) % 5]);
        }
        
        System.out.println("\nStarting 5-node cluster...");
        System.out.println("Each node initially knows 2 neighbors");
        
        for (GossipProtocol gossip : gossips) {
            gossip.start();
        }
        
        // Check convergence over time
        System.out.println("\n--- Gossip Rounds ---");
        
        for (int round = 1; round <= 5; round++) {
            Thread.sleep(1000);
            
            int totalKnown = 0;
            for (GossipProtocol gossip : gossips) {
                totalKnown += gossip.getMembershipList().size();
            }
            
            double avgKnown = totalKnown / 5.0;
            System.out.println("Round " + round + ": Average nodes known = " + 
                String.format("%.1f", avgKnown) + " / 5");
        }
        
        System.out.println("\nFinal membership (node-1):");
        gossips[0].printMembership();
        
        // Cleanup
        for (GossipProtocol gossip : gossips) {
            gossip.stop();
        }
        
        System.out.println("\nEventual Consistency:");
        System.out.println("  • Information spreads exponentially");
        System.out.println("  • All nodes eventually converge to same view");
        System.out.println("  • No global synchronization needed");
        System.out.println("  • Tolerates network partitions");
        
        System.out.println("\nReal-World Usage:");
        System.out.println("  • Cassandra: Cluster membership");
        System.out.println("  • Consul: Service discovery");
        System.out.println("  • Amazon DynamoDB: Anti-entropy");
        System.out.println("  • Riak: Cluster coordination");
    }
}
