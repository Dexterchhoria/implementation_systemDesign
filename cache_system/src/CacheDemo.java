public class CacheDemo {
    
    public static void main(String[] args) {
        System.out.println("=".repeat(60));
        System.out.println("CACHE SYSTEM DEMONSTRATION");
        System.out.println("=".repeat(60));
        
        testLRUCache();
        testLFUCache();
        testFIFOCache();
        comparePerformance();
    }
    
    private static void testLRUCache() {
        System.out.println("\n1. LRU CACHE (Least Recently Used)");
        System.out.println("-".repeat(60));
        
        Cache<String, String> cache = new LRUCache<>(3);
        
        System.out.println("Capacity: 3");
        System.out.println("\nOperations:");
        
        cache.put("A", "Alice");
        System.out.println("PUT A -> Cache: [A]");
        
        cache.put("B", "Bob");
        System.out.println("PUT B -> Cache: [A, B]");
        
        cache.put("C", "Charlie");
        System.out.println("PUT C -> Cache: [A, B, C]");
        
        System.out.println("\nGET A -> " + cache.get("A") + " (A moved to front)");
        System.out.println("Cache order: [B, C, A]");
        
        cache.put("D", "David");
        System.out.println("\nPUT D -> Cache: [C, A, D] (B evicted - least recently used)");
        
        System.out.println("\nGET B -> " + cache.get("B") + " (cache miss)");
        System.out.println("GET A -> " + cache.get("A") + " (cache hit)");
        
        System.out.println("\n" + cache.getStats());
    }
    
    private static void testLFUCache() {
        System.out.println("\n\n2. LFU CACHE (Least Frequently Used)");
        System.out.println("-".repeat(60));
        
        Cache<String, String> cache = new LFUCache<>(3);
        
        System.out.println("Capacity: 3");
        System.out.println("\nOperations:");
        
        cache.put("A", "Alice");
        System.out.println("PUT A -> Cache: [A:1]");
        
        cache.put("B", "Bob");
        System.out.println("PUT B -> Cache: [A:1, B:1]");
        
        cache.put("C", "Charlie");
        System.out.println("PUT C -> Cache: [A:1, B:1, C:1]");
        
        cache.get("A");
        cache.get("A");
        System.out.println("\nGET A (twice) -> Cache: [A:3, B:1, C:1]");
        
        cache.put("D", "David");
        System.out.println("PUT D -> Cache: [A:3, C:1, D:1] (B evicted - lowest frequency)");
        
        System.out.println("\nGET B -> " + cache.get("B") + " (cache miss)");
        System.out.println("GET A -> " + cache.get("A") + " (cache hit)");
        
        System.out.println("\n" + cache.getStats());
    }
    
    private static void testFIFOCache() {
        System.out.println("\n\n3. FIFO CACHE (First In First Out)");
        System.out.println("-".repeat(60));
        
        Cache<String, String> cache = new FIFOCache<>(3);
        
        System.out.println("Capacity: 3");
        System.out.println("\nOperations:");
        
        cache.put("A", "Alice");
        System.out.println("PUT A -> Cache: [A]");
        
        cache.put("B", "Bob");
        System.out.println("PUT B -> Cache: [A, B]");
        
        cache.put("C", "Charlie");
        System.out.println("PUT C -> Cache: [A, B, C]");
        
        cache.get("A");
        System.out.println("\nGET A -> " + cache.get("A") + " (no effect on eviction order)");
        
        cache.put("D", "David");
        System.out.println("PUT D -> Cache: [B, C, D] (A evicted - first in)");
        
        System.out.println("\nGET A -> " + cache.get("A") + " (cache miss - was evicted)");
        System.out.println("GET B -> " + cache.get("B") + " (cache hit)");
        
        System.out.println("\n" + cache.getStats());
    }
    
    private static void comparePerformance() {
        System.out.println("\n\n4. PERFORMANCE COMPARISON");
        System.out.println("-".repeat(60));
        System.out.println("Simulating real-world access patterns...\n");
        
        // Scenario: Some items accessed frequently, some rarely
        String[] accessPattern = {
            "page1", "page2", "page3", "page4", "page5",
            "page1", "page1", "page2", "page1", // page1 is hot
            "page6", "page7", "page8",
            "page1", "page2", "page1", // page1 still hot
            "page9", "page10",
            "page1", "page1", "page2" // page1 very hot
        };
        
        Cache<String, String> lru = new LRUCache<>(5);
        Cache<String, String> lfu = new LFUCache<>(5);
        Cache<String, String> fifo = new FIFOCache<>(5);
        
        // Simulate access pattern
        for (String page : accessPattern) {
            simulateAccess(lru, page);
            simulateAccess(lfu, page);
            simulateAccess(fifo, page);
        }
        
        System.out.println("Access Pattern: 20 requests, 10 unique pages, cache size: 5");
        System.out.println("Hot item: 'page1' accessed 8 times\n");
        
        System.out.println("LRU Cache:  " + lru.getStats());
        System.out.println("LFU Cache:  " + lfu.getStats());
        System.out.println("FIFO Cache: " + fifo.getStats());
        
        System.out.println("\nConclusion:");
        System.out.println("- LFU performs best when there are hot items (high frequency)");
        System.out.println("- LRU performs well for general workloads");
        System.out.println("- FIFO has lowest hit rate (ignores access patterns)");
    }
    
    private static void simulateAccess(Cache<String, String> cache, String key) {
        String value = cache.get(key);
        if (value == null) {
            // Cache miss - fetch from "database" and cache it
            cache.put(key, "Data for " + key);
        }
    }
}
