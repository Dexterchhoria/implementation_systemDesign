import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Circuit Breaker Implementation
 * - Prevents cascading failures
 * - Three states: CLOSED, OPEN, HALF_OPEN
 * - Automatic recovery testing
 */
public class CircuitBreaker {
    
    public enum State {
        CLOSED,    // Normal operation
        OPEN,      // Failing, reject requests
        HALF_OPEN  // Testing if service recovered
    }
    
    private final int failureThreshold;
    private final long timeoutMs;
    private final long retryTimeoutMs;
    
    private final AtomicReference<State> state;
    private final AtomicInteger failureCount;
    private final AtomicInteger successCount;
    private final AtomicLong lastFailureTime;
    private final AtomicInteger totalRequests;
    private final AtomicInteger rejectedRequests;
    
    public CircuitBreaker(int failureThreshold, long timeoutMs, long retryTimeoutMs) {
        this.failureThreshold = failureThreshold;
        this.timeoutMs = timeoutMs;
        this.retryTimeoutMs = retryTimeoutMs;
        
        this.state = new AtomicReference<>(State.CLOSED);
        this.failureCount = new AtomicInteger(0);
        this.successCount = new AtomicInteger(0);
        this.lastFailureTime = new AtomicLong(0);
        this.totalRequests = new AtomicInteger(0);
        this.rejectedRequests = new AtomicInteger(0);
    }
    
    /**
     * Execute operation with circuit breaker protection
     */
    public <T> T execute(Operation<T> operation) throws Exception {
        totalRequests.incrementAndGet();
        
        // Check if circuit should transition to HALF_OPEN
        if (state.get() == State.OPEN) {
            if (System.currentTimeMillis() - lastFailureTime.get() >= retryTimeoutMs) {
                state.set(State.HALF_OPEN);
                System.out.println("[Circuit Breaker] Transitioning to HALF_OPEN (testing recovery)");
            } else {
                rejectedRequests.incrementAndGet();
                throw new CircuitBreakerOpenException("Circuit breaker is OPEN");
            }
        }
        
        try {
            // Execute operation
            T result = operation.execute();
            onSuccess();
            return result;
            
        } catch (Exception e) {
            onFailure();
            throw e;
        }
    }
    
    /**
     * Record successful operation
     */
    private void onSuccess() {
        successCount.incrementAndGet();
        
        if (state.get() == State.HALF_OPEN) {
            // Service recovered, close circuit
            state.set(State.CLOSED);
            failureCount.set(0);
            System.out.println("[Circuit Breaker] Service recovered → CLOSED");
        }
    }
    
    /**
     * Record failed operation
     */
    private void onFailure() {
        lastFailureTime.set(System.currentTimeMillis());
        int failures = failureCount.incrementAndGet();
        
        if (state.get() == State.HALF_OPEN) {
            // Still failing, reopen circuit
            state.set(State.OPEN);
            System.out.println("[Circuit Breaker] Still failing → OPEN");
            
        } else if (failures >= failureThreshold) {
            // Too many failures, open circuit
            state.set(State.OPEN);
            System.out.println(String.format(
                "[Circuit Breaker] Threshold reached (%d failures) → OPEN",
                failures));
        }
    }
    
    /**
     * Get current state
     */
    public State getState() {
        return state.get();
    }
    
    /**
     * Get statistics
     */
    public String getStats() {
        return String.format(
            "State: %s, Total: %d, Success: %d, Failures: %d, Rejected: %d, Success Rate: %.1f%%",
            state.get(),
            totalRequests.get(),
            successCount.get(),
            failureCount.get(),
            rejectedRequests.get(),
            totalRequests.get() > 0 ? 
                (successCount.get() * 100.0 / totalRequests.get()) : 0
        );
    }
    
    /**
     * Reset circuit breaker
     */
    public void reset() {
        state.set(State.CLOSED);
        failureCount.set(0);
        successCount.set(0);
        lastFailureTime.set(0);
    }
    
    /**
     * Operation interface
     */
    @FunctionalInterface
    public interface Operation<T> {
        T execute() throws Exception;
    }
    
    /**
     * Exception thrown when circuit is open
     */
    public static class CircuitBreakerOpenException extends Exception {
        public CircuitBreakerOpenException(String message) {
            super(message);
        }
    }
}
