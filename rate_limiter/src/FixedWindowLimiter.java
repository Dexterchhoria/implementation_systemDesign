import java.util.concurrent.ConcurrentHashMap;

/**
 * Fixed Window Counter Algorithm
 * - Divides time into fixed windows
 * - Counts requests per window
 * - Simple but has boundary burst problem
 */
public class FixedWindowLimiter implements RateLimiter {
    private final int maxRequests;
    private final long windowSizeMs;
    private final ConcurrentHashMap<String, WindowData> windows;
    
    private static class WindowData {
        int count;
        long startTime;
        
        WindowData(int count, long startTime) {
            this.count = count;
            this.startTime = startTime;
        }
    }
    
    public FixedWindowLimiter(int maxRequests, long windowSizeSeconds) {
        this.maxRequests = maxRequests;
        this.windowSizeMs = windowSizeSeconds * 1000;
        this.windows = new ConcurrentHashMap<>();
    }
    
    @Override
    public synchronized boolean allowRequest(String userId) {
        long currentTime = System.currentTimeMillis();
        WindowData window = windows.computeIfAbsent(userId, 
            k -> new WindowData(0, currentTime));
        
        // Reset window if expired
        if (currentTime - window.startTime >= windowSizeMs) {
            window.count = 0;
            window.startTime = currentTime;
        }
        
        // Check limit
        if (window.count < maxRequests) {
            window.count++;
            return true;
        }
        
        return false;
    }
}
