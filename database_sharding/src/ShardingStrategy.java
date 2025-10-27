import java.util.List;

/**
 * Interface for different sharding strategies
 */
public interface ShardingStrategy {
    /**
     * Determine which shard a key belongs to
     * @param key The key to shard
     * @param shards Available shards
     * @return The shard for this key
     */
    Shard getShard(String key, List<Shard> shards);
    
    /**
     * Get strategy name
     */
    String getName();
}
