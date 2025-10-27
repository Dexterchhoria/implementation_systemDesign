import java.util.concurrent.ConcurrentHashMap;
import java.util.LinkedList;

/**
 * Sliding Window Log Algorithm
 * - Keeps timestamp of each request
 * - More accurate but memory-intensive
 * - No boundary issues
 */
public class SlidingWindowLogLimiter implements RateLimiter {
    private final int maxRequests;
    private final long windowSizeMs;
    private final ConcurrentHashMap<String, LinkedList<Long>> requestLogs;
    
    public SlidingWindowLogLimiter(int maxRequests, long windowSizeSeconds) {
        this.maxRequests = maxRequests;
        this.windowSizeMs = windowSizeSeconds * 1000;
        this.requestLogs = new ConcurrentHashMap<>();
    }
    
    @Override
    public synchronized boolean allowRequest(String userId) {
        long currentTime = System.currentTimeMillis();
        LinkedList<Long> log = requestLogs.computeIfAbsent(userId, 
            k -> new LinkedList<>());
        
        // Remove old requests outside window
        while (!log.isEmpty() && currentTime - log.getFirst() >= windowSizeMs) {
            log.removeFirst();
        }
        
        // Check limit
        if (log.size() < maxRequests) {
            log.addLast(currentTime);
            return true;
        }
        
        return false;
    }
}
