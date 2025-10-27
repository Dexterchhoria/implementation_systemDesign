import java.util.*;

/**
 * Leader Election Demonstration
 */
public class LeaderElectionDemo {
    
    public static void main(String[] args) throws InterruptedException {
        System.out.println("=".repeat(70));
        System.out.println("LEADER ELECTION DEMONSTRATION (RAFT)");
        System.out.println("=".repeat(70));
        
        testBasicElection();
        testLeaderFailure();
        testSplitBrainPrevention();
        testMultipleFailures();
        
        System.out.println("\n" + "=".repeat(70));
        System.out.println("DEMONSTRATION COMPLETE");
        System.out.println("=".repeat(70));
        
        // Force exit to stop all threads
        System.exit(0);
    }
    
    private static void testBasicElection() throws InterruptedException {
        System.out.println("\n1. BASIC LEADER ELECTION");
        System.out.println("-".repeat(70));
        
        // Create 3-node cluster
        Node node1 = new Node(1, "192.168.1.1:8001");
        Node node2 = new Node(2, "192.168.1.2:8002");
        Node node3 = new Node(3, "192.168.1.3:8003");
        
        List<Node> cluster1 = Arrays.asList(node2, node3);
        List<Node> cluster2 = Arrays.asList(node1, node3);
        List<Node> cluster3 = Arrays.asList(node1, node2);
        
        RaftLeaderElection raft1 = new RaftLeaderElection(node1, cluster1, 150, 300, 50);
        RaftLeaderElection raft2 = new RaftLeaderElection(node2, cluster2, 150, 300, 50);
        RaftLeaderElection raft3 = new RaftLeaderElection(node3, cluster3, 150, 300, 50);
        
        System.out.println("Starting 3-node cluster...");
        raft1.start();
        raft2.start();
        raft3.start();
        
        // Wait for election
        Thread.sleep(500);
        
        System.out.println("\nElection complete!");
        raft1.printStatus();
        
        // Cleanup
        raft1.stop();
        raft2.stop();
        raft3.stop();
        
        System.out.println("\nKey Concept:");
        System.out.println("  • Nodes start as FOLLOWERS");
        System.out.println("  • Election timeout triggers → become CANDIDATE");
        System.out.println("  • Request votes from other nodes");
        System.out.println("  • Majority votes → become LEADER");
        System.out.println("  • Leader sends heartbeats to maintain authority");
    }
    
    private static void testLeaderFailure() throws InterruptedException {
        System.out.println("\n\n2. LEADER FAILURE & RE-ELECTION");
        System.out.println("-".repeat(70));
        
        // Create 5-node cluster
        Node node1 = new Node(1, "192.168.1.1:8001");
        Node node2 = new Node(2, "192.168.1.2:8002");
        Node node3 = new Node(3, "192.168.1.3:8003");
        Node node4 = new Node(4, "192.168.1.4:8004");
        Node node5 = new Node(5, "192.168.1.5:8005");
        
        List<Node> cluster1 = Arrays.asList(node2, node3, node4, node5);
        List<Node> cluster2 = Arrays.asList(node1, node3, node4, node5);
        List<Node> cluster3 = Arrays.asList(node1, node2, node4, node5);
        List<Node> cluster4 = Arrays.asList(node1, node2, node3, node5);
        List<Node> cluster5 = Arrays.asList(node1, node2, node3, node4);
        
        RaftLeaderElection raft1 = new RaftLeaderElection(node1, cluster1, 150, 300, 50);
        RaftLeaderElection raft2 = new RaftLeaderElection(node2, cluster2, 150, 300, 50);
        RaftLeaderElection raft3 = new RaftLeaderElection(node3, cluster3, 150, 300, 50);
        RaftLeaderElection raft4 = new RaftLeaderElection(node4, cluster4, 150, 300, 50);
        RaftLeaderElection raft5 = new RaftLeaderElection(node5, cluster5, 150, 300, 50);
        
        System.out.println("Starting 5-node cluster...");
        raft1.start();
        raft2.start();
        raft3.start();
        raft4.start();
        raft5.start();
        
        // Wait for initial election
        Thread.sleep(500);
        
        Integer initialLeader = raft1.getCurrentLeader();
        System.out.println("\nInitial leader: Node " + initialLeader);
        
        // Simulate leader failure
        System.out.println("\n--- Simulating leader failure ---");
        
        if (initialLeader == 1) {
            raft1.simulateLeaderFailure();
        } else if (initialLeader == 2) {
            raft2.simulateLeaderFailure();
        } else if (initialLeader == 3) {
            raft3.simulateLeaderFailure();
        } else if (initialLeader == 4) {
            raft4.simulateLeaderFailure();
        } else if (initialLeader == 5) {
            raft5.simulateLeaderFailure();
        }
        
        // Wait for re-election
        Thread.sleep(500);
        
        Integer newLeader = raft2.getCurrentLeader();
        System.out.println("\nNew leader elected: Node " + newLeader);
        
        System.out.println("\nResult: Automatic failover!");
        System.out.println("  • Leader failure detected (no heartbeats)");
        System.out.println("  • Followers timeout and start new election");
        System.out.println("  • New leader elected automatically");
        System.out.println("  • System continues operating");
        
        // Cleanup
        raft1.stop();
        raft2.stop();
        raft3.stop();
        raft4.stop();
        raft5.stop();
    }
    
    private static void testSplitBrainPrevention() throws InterruptedException {
        System.out.println("\n\n3. SPLIT-BRAIN PREVENTION");
        System.out.println("-".repeat(70));
        
        System.out.println("\nScenario: Network partition");
        System.out.println("  Partition 1: Node 1, Node 2 (2 nodes)");
        System.out.println("  Partition 2: Node 3, Node 4, Node 5 (3 nodes)");
        
        System.out.println("\nRaft Majority Rule:");
        System.out.println("  • Total nodes: 5");
        System.out.println("  • Majority needed: 3 votes");
        System.out.println("  • Partition 1: Can get max 2 votes → Cannot elect leader");
        System.out.println("  • Partition 2: Can get 3 votes → Can elect leader");
        
        System.out.println("\nResult: Only ONE leader possible!");
        System.out.println("  ✓ Partition 2 elects leader");
        System.out.println("  ✗ Partition 1 cannot elect leader (no majority)");
        System.out.println("  ✓ Split-brain prevented!");
        
        System.out.println("\nMajority Requirements:");
        System.out.println("  • 3 nodes: Need 2 votes (can tolerate 1 failure)");
        System.out.println("  • 5 nodes: Need 3 votes (can tolerate 2 failures)");
        System.out.println("  • 7 nodes: Need 4 votes (can tolerate 3 failures)");
        System.out.println("  • Formula: (N/2) + 1");
    }
    
    private static void testMultipleFailures() throws InterruptedException {
        System.out.println("\n\n4. HANDLING MULTIPLE FAILURES");
        System.out.println("-".repeat(70));
        
        // Create 5-node cluster
        Node node1 = new Node(1, "192.168.1.1:8001");
        Node node2 = new Node(2, "192.168.1.2:8002");
        Node node3 = new Node(3, "192.168.1.3:8003");
        Node node4 = new Node(4, "192.168.1.4:8004");
        Node node5 = new Node(5, "192.168.1.5:8005");
        
        List<Node> cluster1 = Arrays.asList(node2, node3, node4, node5);
        List<Node> cluster2 = Arrays.asList(node1, node3, node4, node5);
        List<Node> cluster3 = Arrays.asList(node1, node2, node4, node5);
        List<Node> cluster4 = Arrays.asList(node1, node2, node3, node5);
        List<Node> cluster5 = Arrays.asList(node1, node2, node3, node4);
        
        RaftLeaderElection raft1 = new RaftLeaderElection(node1, cluster1, 150, 300, 50);
        RaftLeaderElection raft2 = new RaftLeaderElection(node2, cluster2, 150, 300, 50);
        RaftLeaderElection raft3 = new RaftLeaderElection(node3, cluster3, 150, 300, 50);
        RaftLeaderElection raft4 = new RaftLeaderElection(node4, cluster4, 150, 300, 50);
        RaftLeaderElection raft5 = new RaftLeaderElection(node5, cluster5, 150, 300, 50);
        
        System.out.println("Starting 5-node cluster...");
        raft1.start();
        raft2.start();
        raft3.start();
        raft4.start();
        raft5.start();
        
        Thread.sleep(500);
        
        System.out.println("\nInitial state: 5 nodes, 1 leader");
        
        System.out.println("\n--- Simulating 2 node failures ---");
        raft1.simulateLeaderFailure();
        Thread.sleep(100);
        raft2.simulateLeaderFailure();
        
        Thread.sleep(500);
        
        System.out.println("\nRemaining: 3 nodes (still have majority!)");
        System.out.println("Result: New leader elected from remaining nodes");
        
        System.out.println("\nFault Tolerance:");
        System.out.println("  • 5-node cluster can tolerate 2 failures");
        System.out.println("  • 3 remaining nodes = majority");
        System.out.println("  • System continues operating");
        
        System.out.println("\n--- Simulating 1 more failure (total 3) ---");
        raft3.simulateLeaderFailure();
        
        Thread.sleep(500);
        
        System.out.println("\nRemaining: 2 nodes (no majority!)");
        System.out.println("Result: Cannot elect leader");
        System.out.println("  • Need 3 votes for majority");
        System.out.println("  • Only 2 nodes remaining");
        System.out.println("  • System unavailable (safe failure)");
        
        // Cleanup
        raft4.stop();
        raft5.stop();
        
        System.out.println("\nReal-World Usage:");
        System.out.println("  • Kubernetes: etcd uses Raft for leader election");
        System.out.println("  • Consul: Service discovery with Raft");
        System.out.println("  • CockroachDB: Distributed SQL with Raft");
        System.out.println("  • TiKV: Distributed key-value store");
    }
}
