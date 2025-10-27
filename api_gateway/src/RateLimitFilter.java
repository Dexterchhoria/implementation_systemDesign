import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Rate limiting filter
 * Limits requests per user/IP
 */
public class RateLimitFilter implements Filter {
    private final int maxRequests;
    private final long windowMs;
    private final Map<String, Queue<Long>> requestLog;
    private int rejectedRequests = 0;
    
    public RateLimitFilter(int maxRequests, long windowSeconds) {
        this.maxRequests = maxRequests;
        this.windowMs = windowSeconds * 1000;
        this.requestLog = new ConcurrentHashMap<>();
    }
    
    @Override
    public synchronized Response apply(Request request) {
        String userId = request.getHeader("User-Id");
        if (userId == null) {
            userId = "anonymous";
        }
        
        long now = System.currentTimeMillis();
        Queue<Long> log = requestLog.computeIfAbsent(userId, k -> new LinkedList<>());
        
        // Remove old requests
        while (!log.isEmpty() && now - log.peek() >= windowMs) {
            log.poll();
        }
        
        // Check limit
        if (log.size() >= maxRequests) {
            rejectedRequests++;
            return new Response(429, "Rate limit exceeded");
        }
        
        // Allow request
        log.offer(now);
        return null;
    }
    
    public int getRejectedRequests() {
        return rejectedRequests;
    }
}
