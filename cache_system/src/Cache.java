public interface Cache<K, V> {
    /**
     * Get value for key
     * @param key The key to lookup
     * @return Value if exists, null otherwise
     */
    V get(K key);
    
    /**
     * Put key-value pair in cache
     * @param key The key
     * @param value The value
     */
    void put(K key, V value);
    
    /**
     * Get current cache size
     * @return Number of items in cache
     */
    int size();
    
    /**
     * Get cache statistics
     * @return String with hit/miss stats
     */
    String getStats();
}
