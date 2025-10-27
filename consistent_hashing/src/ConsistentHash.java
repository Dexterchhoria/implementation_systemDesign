import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

/**
 * Consistent Hashing Implementation
 * - Minimizes key redistribution when nodes added/removed
 * - Uses virtual nodes for better distribution
 * - O(log N) lookup time
 */
public class ConsistentHash<T> {
    private final TreeMap<Long, T> ring;
    private final int virtualNodes;
    private final MessageDigest md;
    private int totalKeys = 0;
    private int redistributedKeys = 0;
    
    public ConsistentHash(int virtualNodes) {
        this.ring = new TreeMap<>();
        this.virtualNodes = virtualNodes;
        try {
            this.md = MessageDigest.getInstance("MD5");
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("MD5 not available", e);
        }
    }
    
    /**
     * Add a node to the ring
     */
    public void addNode(T node) {
        for (int i = 0; i < virtualNodes; i++) {
            long hash = hash(node.toString() + "#" + i);
            ring.put(hash, node);
        }
    }
    
    /**
     * Remove a node from the ring
     */
    public void removeNode(T node) {
        for (int i = 0; i < virtualNodes; i++) {
            long hash = hash(node.toString() + "#" + i);
            ring.remove(hash);
        }
    }
    
    /**
     * Get the node responsible for a key
     */
    public T getNode(String key) {
        if (ring.isEmpty()) {
            return null;
        }
        
        long hash = hash(key);
        
        // Find the first node >= hash
        Map.Entry<Long, T> entry = ring.ceilingEntry(hash);
        
        // If not found, wrap around to first node
        if (entry == null) {
            entry = ring.firstEntry();
        }
        
        return entry.getValue();
    }
    
    /**
     * Get distribution statistics
     */
    public Map<T, Integer> getDistribution(List<String> keys) {
        Map<T, Integer> distribution = new HashMap<>();
        
        for (String key : keys) {
            T node = getNode(key);
            distribution.put(node, distribution.getOrDefault(node, 0) + 1);
        }
        
        return distribution;
    }
    
    /**
     * Calculate how many keys would be redistributed
     */
    public int calculateRedistribution(List<String> keys, T newNode) {
        Map<String, T> oldMapping = new HashMap<>();
        for (String key : keys) {
            oldMapping.put(key, getNode(key));
        }
        
        addNode(newNode);
        
        int redistributed = 0;
        for (String key : keys) {
            T newMapping = getNode(key);
            if (!newMapping.equals(oldMapping.get(key))) {
                redistributed++;
            }
        }
        
        return redistributed;
    }
    
    /**
     * Hash function (MD5)
     */
    private long hash(String key) {
        md.reset();
        md.update(key.getBytes());
        byte[] digest = md.digest();
        
        // Use first 8 bytes as long
        long hash = 0;
        for (int i = 0; i < 8; i++) {
            hash = (hash << 8) | (digest[i] & 0xFF);
        }
        
        return hash;
    }
    
    /**
     * Get number of nodes in ring
     */
    public int getNodeCount() {
        return ring.size() / virtualNodes;
    }
    
    /**
     * Get all nodes
     */
    public Set<T> getNodes() {
        return new HashSet<>(ring.values());
    }
}
