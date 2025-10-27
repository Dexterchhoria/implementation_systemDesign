import java.util.HashMap;
import java.util.LinkedHashSet;

/**
 * LFU (Least Frequently Used) Cache
 * - Evicts item with lowest access frequency
 * - Uses frequency buckets for O(1) operations
 * - Good for workloads with hot items
 */
public class LFUCache<K, V> implements Cache<K, V> {
    private final int capacity;
    private int minFreq;
    private final HashMap<K, Node<K, V>> keyToNode;
    private final HashMap<Integer, LinkedHashSet<K>> freqToKeys;
    private int hits = 0;
    private int misses = 0;
    
    private static class Node<K, V> {
        K key;
        V value;
        int freq;
        
        Node(K key, V value) {
            this.key = key;
            this.value = value;
            this.freq = 1;
        }
    }
    
    public LFUCache(int capacity) {
        this.capacity = capacity;
        this.minFreq = 0;
        this.keyToNode = new HashMap<>();
        this.freqToKeys = new HashMap<>();
    }
    
    @Override
    public V get(K key) {
        Node<K, V> node = keyToNode.get(key);
        if (node == null) {
            misses++;
            return null;
        }
        
        hits++;
        updateFrequency(node);
        return node.value;
    }
    
    @Override
    public void put(K key, V value) {
        if (capacity <= 0) return;
        
        Node<K, V> node = keyToNode.get(key);
        
        if (node != null) {
            // Update existing node
            node.value = value;
            updateFrequency(node);
        } else {
            // Add new node
            if (keyToNode.size() >= capacity) {
                evict();
            }
            
            Node<K, V> newNode = new Node<>(key, value);
            keyToNode.put(key, newNode);
            freqToKeys.computeIfAbsent(1, k -> new LinkedHashSet<>()).add(key);
            minFreq = 1;
        }
    }
    
    private void updateFrequency(Node<K, V> node) {
        int oldFreq = node.freq;
        int newFreq = oldFreq + 1;
        
        // Remove from old frequency bucket
        LinkedHashSet<K> oldKeys = freqToKeys.get(oldFreq);
        oldKeys.remove(node.key);
        
        // Update minFreq if needed
        if (oldKeys.isEmpty() && oldFreq == minFreq) {
            minFreq = newFreq;
        }
        
        // Add to new frequency bucket
        node.freq = newFreq;
        freqToKeys.computeIfAbsent(newFreq, k -> new LinkedHashSet<>()).add(node.key);
    }
    
    private void evict() {
        LinkedHashSet<K> minFreqKeys = freqToKeys.get(minFreq);
        if (minFreqKeys == null || minFreqKeys.isEmpty()) return;
        
        // Remove first key (oldest in this frequency)
        K keyToEvict = minFreqKeys.iterator().next();
        minFreqKeys.remove(keyToEvict);
        keyToNode.remove(keyToEvict);
    }
    
    @Override
    public int size() {
        return keyToNode.size();
    }
    
    @Override
    public String getStats() {
        int total = hits + misses;
        double hitRate = total > 0 ? (hits * 100.0 / total) : 0;
        return String.format("Hits: %d, Misses: %d, Hit Rate: %.2f%%", 
            hits, misses, hitRate);
    }
}
