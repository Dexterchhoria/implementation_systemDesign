/**
 * Distributed Lock interface
 */
public interface DistributedLock {
    /**
     * Acquire lock with timeout
     * @param key Lock key
     * @param timeout Timeout in milliseconds
     * @return true if lock acquired, false otherwise
     */
    boolean acquire(String key, long timeout);
    
    /**
     * Release lock
     * @param key Lock key
     * @return true if released, false otherwise
     */
    boolean release(String key);
    
    /**
     * Check if lock is held
     * @param key Lock key
     * @return true if locked
     */
    boolean isLocked(String key);
}
