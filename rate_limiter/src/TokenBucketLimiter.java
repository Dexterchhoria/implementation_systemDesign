import java.util.concurrent.ConcurrentHashMap;

/**
 * Token Bucket Algorithm
 * - Tokens refill at constant rate
 * - Allows bursts up to bucket capacity
 * - Most flexible and commonly used (used by AWS, Stripe, etc.)
 */
public class TokenBucketLimiter implements RateLimiter {
    private final double capacity;
    private final double refillRate; // tokens per second
    private final ConcurrentHashMap<String, BucketData> buckets;
    
    private static class BucketData {
        double tokens;
        long lastRefill;
        
        BucketData(double capacity) {
            this.tokens = capacity;
            this.lastRefill = System.currentTimeMillis();
        }
    }
    
    public TokenBucketLimiter(double capacity, double refillRate) {
        this.capacity = capacity;
        this.refillRate = refillRate;
        this.buckets = new ConcurrentHashMap<>();
    }
    
    @Override
    public synchronized boolean allowRequest(String userId) {
        long currentTime = System.currentTimeMillis();
        BucketData bucket = buckets.computeIfAbsent(userId, 
            k -> new BucketData(capacity));
        
        // Refill tokens based on time elapsed
        long timeElapsed = currentTime - bucket.lastRefill;
        double tokensToAdd = (timeElapsed / 1000.0) * refillRate;
        bucket.tokens = Math.min(capacity, bucket.tokens + tokensToAdd);
        bucket.lastRefill = currentTime;
        
        // Check if we have tokens
        if (bucket.tokens >= 1.0) {
            bucket.tokens -= 1.0;
            return true;
        }
        
        return false;
    }
    
    public synchronized double getTokens(String userId) {
        long currentTime = System.currentTimeMillis();
        BucketData bucket = buckets.get(userId);
        if (bucket == null) return capacity;
        
        long timeElapsed = currentTime - bucket.lastRefill;
        double tokensToAdd = (timeElapsed / 1000.0) * refillRate;
        return Math.min(capacity, bucket.tokens + tokensToAdd);
    }
}
