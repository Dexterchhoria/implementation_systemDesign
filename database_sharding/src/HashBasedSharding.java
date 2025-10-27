import java.util.List;

/**
 * Hash-based sharding (Modulo)
 * - Simple: shard = hash(key) % N
 * - Problem: Adding/removing shards requires massive data migration
 */
public class HashBasedSharding implements ShardingStrategy {
    
    @Override
    public Shard getShard(String key, List<Shard> shards) {
        if (shards.isEmpty()) {
            throw new IllegalStateException("No shards available");
        }
        
        int hash = Math.abs(key.hashCode());
        int index = hash % shards.size();
        return shards.get(index);
    }
    
    @Override
    public String getName() {
        return "Hash-Based (Modulo)";
    }
}
