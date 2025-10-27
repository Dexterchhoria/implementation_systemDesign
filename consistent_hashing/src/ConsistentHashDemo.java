import java.util.*;

public class ConsistentHashDemo {
    
    public static void main(String[] args) {
        System.out.println("=".repeat(60));
        System.out.println("CONSISTENT HASHING DEMONSTRATION");
        System.out.println("=".repeat(60));
        
        compareTraditionalVsConsistent();
        testVirtualNodes();
        testLoadDistribution();
        testScaling();
    }
    
    private static void compareTraditionalVsConsistent() {
        System.out.println("\n1. TRADITIONAL HASHING vs CONSISTENT HASHING");
        System.out.println("-".repeat(60));
        
        int numKeys = 1000;
        List<String> keys = generateKeys(numKeys);
        
        // Traditional hashing
        System.out.println("TRADITIONAL HASHING (hash % N):");
        System.out.println("Initial: 3 servers");
        
        Map<String, Integer> traditionalBefore = new HashMap<>();
        for (String key : keys) {
            int server = Math.abs(key.hashCode()) % 3;
            traditionalBefore.put(key, server);
        }
        
        System.out.println("Adding 4th server...");
        int traditionalMoved = 0;
        for (String key : keys) {
            int oldServer = traditionalBefore.get(key);
            int newServer = Math.abs(key.hashCode()) % 4;
            if (oldServer != newServer) {
                traditionalMoved++;
            }
        }
        
        System.out.println(String.format("  Keys remapped: %d / %d (%.1f%%)",
            traditionalMoved, numKeys, (traditionalMoved * 100.0 / numKeys)));
        
        // Consistent hashing
        System.out.println("\nCONSISTENT HASHING:");
        System.out.println("Initial: 3 servers");
        
        ConsistentHash<String> hash = new ConsistentHash<>(150);
        hash.addNode("Server1");
        hash.addNode("Server2");
        hash.addNode("Server3");
        
        Map<String, String> consistentBefore = new HashMap<>();
        for (String key : keys) {
            consistentBefore.put(key, hash.getNode(key));
        }
        
        System.out.println("Adding 4th server...");
        hash.addNode("Server4");
        
        int consistentMoved = 0;
        for (String key : keys) {
            String oldServer = consistentBefore.get(key);
            String newServer = hash.getNode(key);
            if (!oldServer.equals(newServer)) {
                consistentMoved++;
            }
        }
        
        System.out.println(String.format("  Keys remapped: %d / %d (%.1f%%)",
            consistentMoved, numKeys, (consistentMoved * 100.0 / numKeys)));
        
        System.out.println("\nResult:");
        System.out.println(String.format("  Traditional: %.1f%% keys moved",
            (traditionalMoved * 100.0 / numKeys)));
        System.out.println(String.format("  Consistent:  %.1f%% keys moved",
            (consistentMoved * 100.0 / numKeys)));
        System.out.println("  Benefit: " + 
            String.format("%.1fx less disruption", 
                (double) traditionalMoved / consistentMoved));
    }
    
    private static void testVirtualNodes() {
        System.out.println("\n\n2. VIRTUAL NODES (Load Distribution)");
        System.out.println("-".repeat(60));
        
        int numKeys = 10000;
        List<String> keys = generateKeys(numKeys);
        
        // Few virtual nodes
        System.out.println("With 10 virtual nodes per server:");
        ConsistentHash<String> hashFew = new ConsistentHash<>(10);
        hashFew.addNode("Server1");
        hashFew.addNode("Server2");
        hashFew.addNode("Server3");
        
        Map<String, Integer> distFew = hashFew.getDistribution(keys);
        printDistribution(distFew, numKeys);
        
        // Many virtual nodes
        System.out.println("\nWith 150 virtual nodes per server:");
        ConsistentHash<String> hashMany = new ConsistentHash<>(150);
        hashMany.addNode("Server1");
        hashMany.addNode("Server2");
        hashMany.addNode("Server3");
        
        Map<String, Integer> distMany = hashMany.getDistribution(keys);
        printDistribution(distMany, numKeys);
        
        System.out.println("\nResult: More virtual nodes → Better distribution");
        System.out.println("Recommended: 100-200 virtual nodes per server");
    }
    
    private static void testLoadDistribution() {
        System.out.println("\n\n3. LOAD DISTRIBUTION ACROSS SERVERS");
        System.out.println("-".repeat(60));
        
        ConsistentHash<String> hash = new ConsistentHash<>(150);
        hash.addNode("Server1");
        hash.addNode("Server2");
        hash.addNode("Server3");
        hash.addNode("Server4");
        hash.addNode("Server5");
        
        int numKeys = 10000;
        List<String> keys = generateKeys(numKeys);
        
        System.out.println("Distributing 10,000 keys across 5 servers:");
        Map<String, Integer> distribution = hash.getDistribution(keys);
        
        System.out.println("\nDistribution:");
        for (Map.Entry<String, Integer> entry : distribution.entrySet()) {
            double percentage = (entry.getValue() * 100.0) / numKeys;
            String bar = "█".repeat((int)(percentage / 2));
            System.out.println(String.format("  %s: %4d keys (%.1f%%) %s",
                entry.getKey(), entry.getValue(), percentage, bar));
        }
        
        // Calculate standard deviation
        double avg = numKeys / 5.0;
        double variance = 0;
        for (int count : distribution.values()) {
            variance += Math.pow(count - avg, 2);
        }
        double stdDev = Math.sqrt(variance / 5);
        
        System.out.println(String.format("\nAverage: %.0f keys per server", avg));
        System.out.println(String.format("Std Dev: %.1f (%.1f%% of average)",
            stdDev, (stdDev / avg) * 100));
        System.out.println("\nResult: Even distribution with low variance");
    }
    
    private static void testScaling() {
        System.out.println("\n\n4. SCALING (Adding/Removing Servers)");
        System.out.println("-".repeat(60));
        
        ConsistentHash<String> hash = new ConsistentHash<>(150);
        hash.addNode("Server1");
        hash.addNode("Server2");
        hash.addNode("Server3");
        
        int numKeys = 1000;
        List<String> keys = generateKeys(numKeys);
        
        System.out.println("Initial: 3 servers, 1000 keys");
        Map<String, Integer> dist1 = hash.getDistribution(keys);
        printDistribution(dist1, numKeys);
        
        // Save initial mapping
        Map<String, String> mapping1 = new HashMap<>();
        for (String key : keys) {
            mapping1.put(key, hash.getNode(key));
        }
        
        // Add server
        System.out.println("\nAdding Server4...");
        hash.addNode("Server4");
        
        int moved = 0;
        for (String key : keys) {
            if (!mapping1.get(key).equals(hash.getNode(key))) {
                moved++;
            }
        }
        
        Map<String, Integer> dist2 = hash.getDistribution(keys);
        printDistribution(dist2, numKeys);
        System.out.println(String.format("Keys moved: %d (%.1f%%)",
            moved, (moved * 100.0 / numKeys)));
        
        // Remove server
        System.out.println("\nRemoving Server2...");
        Map<String, String> mapping2 = new HashMap<>();
        for (String key : keys) {
            mapping2.put(key, hash.getNode(key));
        }
        
        hash.removeNode("Server2");
        
        moved = 0;
        for (String key : keys) {
            String oldServer = mapping2.get(key);
            String newServer = hash.getNode(key);
            if (oldServer.equals("Server2") || !oldServer.equals(newServer)) {
                moved++;
            }
        }
        
        Map<String, Integer> dist3 = hash.getDistribution(keys);
        printDistribution(dist3, numKeys);
        System.out.println(String.format("Keys moved: %d (%.1f%%)",
            moved, (moved * 100.0 / numKeys)));
        
        System.out.println("\nResult: Minimal key movement during scaling");
        System.out.println("Use case: Elastic scaling, auto-scaling groups");
    }
    
    private static List<String> generateKeys(int count) {
        List<String> keys = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            keys.add("key:" + i);
        }
        return keys;
    }
    
    private static void printDistribution(Map<String, Integer> dist, int total) {
        List<Map.Entry<String, Integer>> sorted = new ArrayList<>(dist.entrySet());
        sorted.sort(Map.Entry.comparingByKey());
        
        for (Map.Entry<String, Integer> entry : sorted) {
            double percentage = (entry.getValue() * 100.0) / total;
            System.out.println(String.format("  %s: %4d keys (%.1f%%)",
                entry.getKey(), entry.getValue(), percentage));
        }
    }
}
