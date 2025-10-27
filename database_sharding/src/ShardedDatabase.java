import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Sharded Database Implementation
 * - Distributes data across multiple shards
 * - Supports multiple sharding strategies
 * - Handles shard failures and rebalancing
 */
public class ShardedDatabase {
    private final List<Shard> shards;
    private final ShardingStrategy strategy;
    private final Map<String, String> shardMapping; // Track which shard has which key
    
    public ShardedDatabase(ShardingStrategy strategy) {
        this.shards = new ArrayList<>();
        this.strategy = strategy;
        this.shardMapping = new ConcurrentHashMap<>();
    }
    
    /**
     * Add a new shard to the database
     */
    public void addShard(Shard shard) {
        shards.add(shard);
        System.out.println("[Sharded DB] Added shard: " + shard.getId());
    }
    
    /**
     * Put a key-value pair
     */
    public void put(String key, String value) {
        Shard shard = strategy.getShard(key, getHealthyShards());
        shard.put(key, value);
        shardMapping.put(key, shard.getId());
    }
    
    /**
     * Get a value by key
     */
    public String get(String key) {
        // Try to use mapping first for efficiency
        String shardId = shardMapping.get(key);
        if (shardId != null) {
            Shard shard = findShardById(shardId);
            if (shard != null && shard.isHealthy()) {
                return shard.get(key);
            }
        }
        
        // Fallback: search all shards
        for (Shard shard : getHealthyShards()) {
            if (shard.contains(key)) {
                shardMapping.put(key, shard.getId());
                return shard.get(key);
            }
        }
        
        return null;
    }
    
    /**
     * Get all healthy shards
     */
    private List<Shard> getHealthyShards() {
        List<Shard> healthy = new ArrayList<>();
        for (Shard shard : shards) {
            if (shard.isHealthy()) {
                healthy.add(shard);
            }
        }
        
        if (healthy.isEmpty()) {
            throw new IllegalStateException("No healthy shards available");
        }
        
        return healthy;
    }
    
    /**
     * Find shard by ID
     */
    private Shard findShardById(String id) {
        for (Shard shard : shards) {
            if (shard.getId().equals(id)) {
                return shard;
            }
        }
        return null;
    }
    
    /**
     * Get statistics for all shards
     */
    public void printStats() {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("DATABASE SHARDING STATISTICS");
        System.out.println("=".repeat(60));
        System.out.println("Strategy: " + strategy.getName());
        System.out.println("Total Shards: " + shards.size());
        System.out.println();
        
        int totalData = 0;
        int totalQueries = 0;
        
        for (Shard shard : shards) {
            System.out.println(shard);
            totalData += shard.size();
            totalQueries += shard.getQueryCount();
        }
        
        System.out.println();
        System.out.println("Total Data: " + totalData + " records");
        System.out.println("Total Queries: " + totalQueries);
        System.out.println("Average per Shard: " + (totalData / shards.size()) + " records");
        
        // Calculate distribution balance
        double avgSize = (double) totalData / shards.size();
        double variance = 0;
        for (Shard shard : shards) {
            variance += Math.pow(shard.size() - avgSize, 2);
        }
        double stdDev = Math.sqrt(variance / shards.size());
        System.out.println("Distribution StdDev: " + String.format("%.2f", stdDev));
        System.out.println("=".repeat(60));
    }
    
    /**
     * Get shard distribution details
     */
    public Map<String, Integer> getDistribution() {
        Map<String, Integer> distribution = new LinkedHashMap<>();
        for (Shard shard : shards) {
            distribution.put(shard.getId(), shard.size());
        }
        return distribution;
    }
    
    /**
     * Simulate shard failure
     */
    public void markShardUnhealthy(String shardId) {
        Shard shard = findShardById(shardId);
        if (shard != null) {
            shard.setHealthy(false);
            System.out.println("[Sharded DB] Marked shard " + shardId + " as unhealthy");
        }
    }
    
    /**
     * Rebalance data across shards (for demonstration)
     */
    public void rebalance() {
        System.out.println("\n[Sharded DB] Starting rebalance...");
        
        // Collect all data
        Map<String, String> allData = new HashMap<>();
        for (Shard shard : shards) {
            allData.putAll(shard.getAllData());
        }
        
        // Clear all shards
        for (Shard shard : shards) {
            shard.getAllData().clear();
        }
        
        // Redistribute
        shardMapping.clear();
        for (Map.Entry<String, String> entry : allData.entrySet()) {
            put(entry.getKey(), entry.getValue());
        }
        
        System.out.println("[Sharded DB] Rebalance complete");
    }
}
