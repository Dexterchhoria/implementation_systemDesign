import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Simple in-memory lock (single JVM)
 * - Not distributed
 * - Good for understanding concepts
 * - Thread-safe within single process
 */
public class SimpleLock implements DistributedLock {
    private final ConcurrentHashMap<String, ReentrantLock> locks;
    private final ConcurrentHashMap<String, String> owners;
    
    public SimpleLock() {
        this.locks = new ConcurrentHashMap<>();
        this.owners = new ConcurrentHashMap<>();
    }
    
    @Override
    public boolean acquire(String key, long timeout) {
        ReentrantLock lock = locks.computeIfAbsent(key, k -> new ReentrantLock());
        
        try {
            if (lock.tryLock()) {
                String threadId = Thread.currentThread().getName();
                owners.put(key, threadId);
                return true;
            }
            return false;
        } catch (Exception e) {
            return false;
        }
    }
    
    @Override
    public boolean release(String key) {
        ReentrantLock lock = locks.get(key);
        if (lock == null) {
            return false;
        }
        
        String threadId = Thread.currentThread().getName();
        String owner = owners.get(key);
        
        // Only owner can release
        if (owner != null && owner.equals(threadId)) {
            lock.unlock();
            owners.remove(key);
            return true;
        }
        
        return false;
    }
    
    @Override
    public boolean isLocked(String key) {
        ReentrantLock lock = locks.get(key);
        return lock != null && lock.isLocked();
    }
}
