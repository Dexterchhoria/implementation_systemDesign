import java.util.*;

/**
 * Demonstration of different sharding strategies
 */
public class ShardingDemo {
    
    public static void main(String[] args) {
        System.out.println("=".repeat(70));
        System.out.println("DATABASE SHARDING DEMONSTRATION");
        System.out.println("=".repeat(70));
        
        testHashBasedSharding();
        testRangeBasedSharding();
        testConsistentHashing();
        testShardFailure();
        testRebalancing();
    }
    
    private static void testHashBasedSharding() {
        System.out.println("\n1. HASH-BASED SHARDING (MODULO)");
        System.out.println("-".repeat(70));
        
        ShardedDatabase db = new ShardedDatabase(new HashBasedSharding());
        
        // Add 3 shards
        db.addShard(new Shard("shard-1", "db1.example.com", 5432));
        db.addShard(new Shard("shard-2", "db2.example.com", 5432));
        db.addShard(new Shard("shard-3", "db3.example.com", 5432));
        
        System.out.println("\nInserting user data...");
        String[] users = {"alice", "bob", "charlie", "david", "eve", "frank", 
                         "grace", "henry", "iris", "jack", "kate", "leo"};
        
        for (String user : users) {
            db.put("user:" + user, "data_for_" + user);
        }
        
        System.out.println("\nQuerying data:");
        System.out.println("user:alice = " + db.get("user:alice"));
        System.out.println("user:bob = " + db.get("user:bob"));
        
        db.printStats();
        
        System.out.println("\nPros:");
        System.out.println("  ✓ Simple to implement");
        System.out.println("  ✓ Even distribution");
        System.out.println("\nCons:");
        System.out.println("  ✗ Adding/removing shards requires massive data migration");
        System.out.println("  ✗ All data needs to be rehashed");
    }
    
    private static void testRangeBasedSharding() {
        System.out.println("\n\n2. RANGE-BASED SHARDING");
        System.out.println("-".repeat(70));
        
        ShardedDatabase db = new ShardedDatabase(new RangeBasedSharding());
        
        // Add 3 shards
        db.addShard(new Shard("shard-A-I", "db1.example.com", 5432));
        db.addShard(new Shard("shard-J-R", "db2.example.com", 5432));
        db.addShard(new Shard("shard-S-Z", "db3.example.com", 5432));
        
        System.out.println("\nInserting user data (alphabetically distributed)...");
        String[] users = {"alice", "amy", "bob", "charlie", "david", "eve",
                         "john", "kate", "leo", "mike", "sam", "tom", "zoe"};
        
        for (String user : users) {
            db.put("user:" + user, "data_for_" + user);
        }
        
        System.out.println("\nQuerying data:");
        System.out.println("user:alice = " + db.get("user:alice"));
        System.out.println("user:john = " + db.get("user:john"));
        System.out.println("user:zoe = " + db.get("user:zoe"));
        
        db.printStats();
        
        System.out.println("\nPros:");
        System.out.println("  ✓ Good for range queries (e.g., users A-M)");
        System.out.println("  ✓ Easy to understand");
        System.out.println("\nCons:");
        System.out.println("  ✗ Uneven distribution (hotspots)");
        System.out.println("  ✗ Some shards may be overloaded");
    }
    
    private static void testConsistentHashing() {
        System.out.println("\n\n3. CONSISTENT HASHING");
        System.out.println("-".repeat(70));
        
        ConsistentHashSharding strategy = new ConsistentHashSharding(150);
        ShardedDatabase db = new ShardedDatabase(strategy);
        
        // Add 3 shards
        Shard shard1 = new Shard("shard-1", "db1.example.com", 5432);
        Shard shard2 = new Shard("shard-2", "db2.example.com", 5432);
        Shard shard3 = new Shard("shard-3", "db3.example.com", 5432);
        
        db.addShard(shard1);
        db.addShard(shard2);
        db.addShard(shard3);
        
        System.out.println("\nInserting user data...");
        String[] users = {"alice", "bob", "charlie", "david", "eve", "frank",
                         "grace", "henry", "iris", "jack", "kate", "leo",
                         "mike", "nancy", "oscar", "paul", "quinn", "rose"};
        
        for (String user : users) {
            db.put("user:" + user, "data_for_" + user);
        }
        
        System.out.println("\nInitial distribution:");
        db.printStats();
        
        // Add a new shard
        System.out.println("\n\nAdding new shard (shard-4)...");
        Shard shard4 = new Shard("shard-4", "db4.example.com", 5432);
        db.addShard(shard4);
        strategy.addShard(shard4);
        
        // Rebalance
        db.rebalance();
        
        System.out.println("\nDistribution after adding shard:");
        db.printStats();
        
        System.out.println("\nPros:");
        System.out.println("  ✓ Minimal data migration when adding/removing shards");
        System.out.println("  ✓ Even distribution with virtual nodes");
        System.out.println("  ✓ Scalable");
        System.out.println("\nCons:");
        System.out.println("  ✗ More complex to implement");
        System.out.println("  ✗ Requires rebalancing logic");
    }
    
    private static void testShardFailure() {
        System.out.println("\n\n4. HANDLING SHARD FAILURE");
        System.out.println("-".repeat(70));
        
        ShardedDatabase db = new ShardedDatabase(new HashBasedSharding());
        
        db.addShard(new Shard("shard-1", "db1.example.com", 5432));
        db.addShard(new Shard("shard-2", "db2.example.com", 5432));
        db.addShard(new Shard("shard-3", "db3.example.com", 5432));
        
        System.out.println("\nInserting data...");
        for (int i = 1; i <= 9; i++) {
            db.put("key" + i, "value" + i);
        }
        
        System.out.println("\nBefore failure:");
        db.printStats();
        
        System.out.println("\n\nSimulating shard-2 failure...");
        db.markShardUnhealthy("shard-2");
        
        System.out.println("\nTrying to query data:");
        try {
            System.out.println("key1 = " + db.get("key1"));
            System.out.println("key5 = " + db.get("key5"));
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
        
        System.out.println("\nResult: Queries automatically route to healthy shards");
        System.out.println("Note: Data on failed shard is unavailable until recovery");
    }
    
    private static void testRebalancing() {
        System.out.println("\n\n5. DATA REBALANCING");
        System.out.println("-".repeat(70));
        
        ShardedDatabase db = new ShardedDatabase(new HashBasedSharding());
        
        System.out.println("Starting with 2 shards...");
        db.addShard(new Shard("shard-1", "db1.example.com", 5432));
        db.addShard(new Shard("shard-2", "db2.example.com", 5432));
        
        System.out.println("\nInserting 20 records...");
        for (int i = 1; i <= 20; i++) {
            db.put("record" + i, "data" + i);
        }
        
        System.out.println("\nDistribution with 2 shards:");
        Map<String, Integer> dist1 = db.getDistribution();
        for (Map.Entry<String, Integer> entry : dist1.entrySet()) {
            System.out.println("  " + entry.getKey() + ": " + entry.getValue() + " records");
        }
        
        System.out.println("\nAdding 2 more shards...");
        db.addShard(new Shard("shard-3", "db3.example.com", 5432));
        db.addShard(new Shard("shard-4", "db4.example.com", 5432));
        
        db.rebalance();
        
        System.out.println("\nDistribution with 4 shards (after rebalance):");
        Map<String, Integer> dist2 = db.getDistribution();
        for (Map.Entry<String, Integer> entry : dist2.entrySet()) {
            System.out.println("  " + entry.getKey() + ": " + entry.getValue() + " records");
        }
        
        System.out.println("\nRebalancing Strategies:");
        System.out.println("  1. Stop-the-world: Pause writes, move data, resume");
        System.out.println("  2. Gradual migration: Move data in background");
        System.out.println("  3. Dual-write: Write to both old and new shards");
        System.out.println("  4. Consistent hashing: Minimal data movement");
    }
}
