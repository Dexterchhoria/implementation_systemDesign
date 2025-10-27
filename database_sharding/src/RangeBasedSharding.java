import java.util.List;

/**
 * Range-based sharding
 * - Partition by key ranges (A-M, N-Z)
 * - Good for range queries
 * - Problem: Uneven distribution (hotspots)
 */
public class RangeBasedSharding implements ShardingStrategy {
    
    @Override
    public Shard getShard(String key, List<Shard> shards) {
        if (shards.isEmpty()) {
            throw new IllegalStateException("No shards available");
        }
        
        // Simple range partitioning based on first character
        char firstChar = key.toLowerCase().charAt(0);
        int rangeSize = 26 / shards.size(); // Assuming a-z
        
        int shardIndex;
        if (firstChar >= 'a' && firstChar <= 'z') {
            shardIndex = (firstChar - 'a') / Math.max(1, rangeSize);
            shardIndex = Math.min(shardIndex, shards.size() - 1);
        } else {
            // Non-alphabetic keys go to first shard
            shardIndex = 0;
        }
        
        return shards.get(shardIndex);
    }
    
    @Override
    public String getName() {
        return "Range-Based";
    }
}
