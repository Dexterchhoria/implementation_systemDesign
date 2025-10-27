import java.util.concurrent.ConcurrentHashMap;
import java.util.UUID;

/**
 * Redis-based Distributed Lock (Simulated)
 * - Uses SET NX (set if not exists)
 * - Automatic expiration (TTL)
 * - Token-based ownership
 * 
 * In production, use Redis with:
 * SET key value NX PX milliseconds
 */
public class RedisLock implements DistributedLock {
    private final ConcurrentHashMap<String, LockEntry> locks;
    private final long defaultTTL;
    
    private static class LockEntry {
        String token;
        long expiresAt;
        
        LockEntry(String token, long expiresAt) {
            this.token = token;
            this.expiresAt = expiresAt;
        }
        
        boolean isExpired() {
            return System.currentTimeMillis() > expiresAt;
        }
    }
    
    public RedisLock() {
        this(5000); // 5 seconds default TTL
    }
    
    public RedisLock(long defaultTTL) {
        this.locks = new ConcurrentHashMap<>();
        this.defaultTTL = defaultTTL;
    }
    
    @Override
    public synchronized boolean acquire(String key, long timeout) {
        // Clean up expired locks
        LockEntry existing = locks.get(key);
        if (existing != null && existing.isExpired()) {
            locks.remove(key);
            existing = null;
        }
        
        // Try to acquire
        if (existing == null) {
            String token = UUID.randomUUID().toString();
            long expiresAt = System.currentTimeMillis() + defaultTTL;
            locks.put(key, new LockEntry(token, expiresAt));
            
            // Store token in thread-local for release
            Thread.currentThread().setName(token);
            return true;
        }
        
        return false;
    }
    
    @Override
    public synchronized boolean release(String key) {
        LockEntry entry = locks.get(key);
        if (entry == null) {
            return false;
        }
        
        // Only owner can release (check token)
        String token = Thread.currentThread().getName();
        if (entry.token.equals(token)) {
            locks.remove(key);
            return true;
        }
        
        return false;
    }
    
    @Override
    public synchronized boolean isLocked(String key) {
        LockEntry entry = locks.get(key);
        return entry != null && !entry.isExpired();
    }
}
