import java.util.HashMap;
import java.util.LinkedList;
import java.util.Queue;

/**
 * FIFO (First In First Out) Cache
 * - Simplest eviction policy
 * - Evicts oldest inserted item
 * - Ignores access patterns
 */
public class FIFOCache<K, V> implements Cache<K, V> {
    private final int capacity;
    private final HashMap<K, V> map;
    private final Queue<K> queue;
    private int hits = 0;
    private int misses = 0;
    
    public FIFOCache(int capacity) {
        this.capacity = capacity;
        this.map = new HashMap<>();
        this.queue = new LinkedList<>();
    }
    
    @Override
    public V get(K key) {
        V value = map.get(key);
        if (value == null) {
            misses++;
            return null;
        }
        
        hits++;
        return value;
    }
    
    @Override
    public void put(K key, V value) {
        if (map.containsKey(key)) {
            // Update existing value (don't change queue order)
            map.put(key, value);
        } else {
            // Add new entry
            if (map.size() >= capacity) {
                // Evict oldest
                K oldest = queue.poll();
                if (oldest != null) {
                    map.remove(oldest);
                }
            }
            
            map.put(key, value);
            queue.offer(key);
        }
    }
    
    @Override
    public int size() {
        return map.size();
    }
    
    @Override
    public String getStats() {
        int total = hits + misses;
        double hitRate = total > 0 ? (hits * 100.0 / total) : 0;
        return String.format("Hits: %d, Misses: %d, Hit Rate: %.2f%%", 
            hits, misses, hitRate);
    }
}
