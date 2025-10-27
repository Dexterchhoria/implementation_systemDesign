import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

/**
 * Consistent hashing for sharding
 * - Minimal data migration when adding/removing shards
 * - Uses virtual nodes for better distribution
 */
public class ConsistentHashSharding implements ShardingStrategy {
    private final TreeMap<Long, Shard> ring;
    private final int virtualNodes;
    private final MessageDigest md;
    
    public ConsistentHashSharding(int virtualNodes) {
        this.ring = new TreeMap<>();
        this.virtualNodes = virtualNodes;
        try {
            this.md = MessageDigest.getInstance("MD5");
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("MD5 not available", e);
        }
    }
    
    public void addShard(Shard shard) {
        for (int i = 0; i < virtualNodes; i++) {
            long hash = hash(shard.getId() + "#" + i);
            ring.put(hash, shard);
        }
    }
    
    public void removeShard(Shard shard) {
        for (int i = 0; i < virtualNodes; i++) {
            long hash = hash(shard.getId() + "#" + i);
            ring.remove(hash);
        }
    }
    
    @Override
    public Shard getShard(String key, List<Shard> shards) {
        if (ring.isEmpty()) {
            // Initialize ring if empty
            for (Shard shard : shards) {
                addShard(shard);
            }
        }
        
        long hash = hash(key);
        Map.Entry<Long, Shard> entry = ring.ceilingEntry(hash);
        
        if (entry == null) {
            entry = ring.firstEntry();
        }
        
        return entry.getValue();
    }
    
    private long hash(String key) {
        md.reset();
        md.update(key.getBytes());
        byte[] digest = md.digest();
        
        long hash = 0;
        for (int i = 0; i < 8; i++) {
            hash = (hash << 8) | (digest[i] & 0xFF);
        }
        
        return hash;
    }
    
    @Override
    public String getName() {
        return "Consistent Hashing";
    }
}
