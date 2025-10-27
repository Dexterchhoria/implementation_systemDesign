import java.util.concurrent.ConcurrentHashMap;

/**
 * Sliding Window Counter Algorithm
 * - Hybrid of fixed window and sliding log
 * - Uses weighted count from previous window
 * - Good balance of accuracy and efficiency
 */
public class SlidingWindowCounterLimiter implements RateLimiter {
    private final int maxRequests;
    private final long windowSizeMs;
    private final ConcurrentHashMap<String, WindowData> windows;
    
    private static class WindowData {
        int prevCount;
        int currCount;
        long currStart;
        
        WindowData() {
            this.prevCount = 0;
            this.currCount = 0;
            this.currStart = System.currentTimeMillis();
        }
    }
    
    public SlidingWindowCounterLimiter(int maxRequests, long windowSizeSeconds) {
        this.maxRequests = maxRequests;
        this.windowSizeMs = windowSizeSeconds * 1000;
        this.windows = new ConcurrentHashMap<>();
    }
    
    @Override
    public synchronized boolean allowRequest(String userId) {
        long currentTime = System.currentTimeMillis();
        WindowData window = windows.computeIfAbsent(userId, k -> new WindowData());
        
        // Check if we need to slide the window
        if (currentTime - window.currStart >= windowSizeMs) {
            window.prevCount = window.currCount;
            window.currCount = 0;
            window.currStart = currentTime;
        }
        
        // Calculate weighted count
        long elapsed = currentTime - window.currStart;
        double prevWeight = 1.0 - ((double) elapsed / windowSizeMs);
        double estimatedCount = (window.prevCount * prevWeight) + window.currCount;
        
        // Check limit
        if (estimatedCount < maxRequests) {
            window.currCount++;
            return true;
        }
        
        return false;
    }
}
