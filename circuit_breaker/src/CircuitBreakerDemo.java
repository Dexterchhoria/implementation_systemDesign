public class CircuitBreakerDemo {
    
    public static void main(String[] args) throws InterruptedException {
        System.out.println("=".repeat(60));
        System.out.println("CIRCUIT BREAKER DEMONSTRATION");
        System.out.println("=".repeat(60));
        
        testBasicFlow();
        testCascadingFailure();
        testAutoRecovery();
        testFallbackStrategy();
    }
    
    private static void testBasicFlow() throws InterruptedException {
        System.out.println("\n1. BASIC CIRCUIT BREAKER FLOW");
        System.out.println("-".repeat(60));
        
        CircuitBreaker breaker = new CircuitBreaker(3, 5000, 2000);
        MockService service = new MockService();
        
        System.out.println("Initial state: " + breaker.getState());
        System.out.println("\nSending requests to healthy service:");
        
        // Successful requests
        for (int i = 1; i <= 3; i++) {
            try {
                String result = breaker.execute(() -> service.call());
                System.out.println("  Request " + i + ": ✓ " + result);
            } catch (Exception e) {
                System.out.println("  Request " + i + ": ✗ " + e.getMessage());
            }
        }
        
        System.out.println("\nService fails, sending more requests:");
        service.setHealthy(false);
        
        // Failed requests
        for (int i = 4; i <= 7; i++) {
            try {
                String result = breaker.execute(() -> service.call());
                System.out.println("  Request " + i + ": ✓ " + result);
            } catch (Exception e) {
                System.out.println("  Request " + i + ": ✗ " + e.getMessage());
            }
        }
        
        System.out.println("\nFinal state: " + breaker.getState());
        System.out.println(breaker.getStats());
    }
    
    private static void testCascadingFailure() throws InterruptedException {
        System.out.println("\n\n2. PREVENTING CASCADING FAILURE");
        System.out.println("-".repeat(60));
        
        MockService service = new MockService();
        service.setHealthy(false);
        service.setLatency(5000); // 5 second timeout
        
        System.out.println("Scenario: Service is down with 5s timeout\n");
        
        // Without circuit breaker
        System.out.println("WITHOUT Circuit Breaker:");
        long start = System.currentTimeMillis();
        
        for (int i = 1; i <= 3; i++) {
            try {
                service.call();
            } catch (Exception e) {
                long elapsed = System.currentTimeMillis() - start;
                System.out.println(String.format("  Request %d failed after %dms",
                    i, elapsed));
                start = System.currentTimeMillis();
            }
        }
        
        System.out.println("  Result: Each request waits 5s (total 15s wasted)");
        
        // With circuit breaker
        System.out.println("\nWITH Circuit Breaker:");
        CircuitBreaker breaker = new CircuitBreaker(2, 5000, 2000);
        
        for (int i = 1; i <= 5; i++) {
            start = System.currentTimeMillis();
            try {
                breaker.execute(() -> service.call());
            } catch (Exception e) {
                long elapsed = System.currentTimeMillis() - start;
                System.out.println(String.format("  Request %d: %s (took %dms)",
                    i, e.getMessage(), elapsed));
            }
        }
        
        System.out.println("  Result: After 2 failures, circuit opens");
        System.out.println("  Benefit: Requests 3-5 fail instantly (1ms vs 5000ms)");
    }
    
    private static void testAutoRecovery() throws InterruptedException {
        System.out.println("\n\n3. AUTOMATIC RECOVERY");
        System.out.println("-".repeat(60));
        
        CircuitBreaker breaker = new CircuitBreaker(2, 5000, 2000);
        MockService service = new MockService();
        
        System.out.println("Step 1: Service fails, circuit opens");
        service.setHealthy(false);
        
        for (int i = 1; i <= 3; i++) {
            try {
                breaker.execute(() -> service.call());
            } catch (Exception e) {
                System.out.println("  Request " + i + ": " + e.getMessage());
            }
        }
        
        System.out.println("\nStep 2: Wait for retry timeout (2 seconds)...");
        Thread.sleep(2100);
        
        System.out.println("\nStep 3: Circuit transitions to HALF_OPEN");
        System.out.println("Current state: " + breaker.getState());
        
        System.out.println("\nStep 4: Service recovers");
        service.setHealthy(true);
        
        try {
            String result = breaker.execute(() -> service.call());
            System.out.println("  Test request: ✓ " + result);
        } catch (Exception e) {
            System.out.println("  Test request: ✗ " + e.getMessage());
        }
        
        System.out.println("\nStep 5: Circuit closes (service recovered)");
        System.out.println("Final state: " + breaker.getState());
        System.out.println("\nResult: Automatic recovery without manual intervention");
    }
    
    private static void testFallbackStrategy() {
        System.out.println("\n\n4. FALLBACK STRATEGY");
        System.out.println("-".repeat(60));
        
        CircuitBreaker breaker = new CircuitBreaker(2, 5000, 2000);
        MockService service = new MockService();
        MockCache cache = new MockCache();
        
        System.out.println("Scenario: Service fails, use cached data\n");
        
        // Populate cache
        cache.put("data", "Cached response from 5 minutes ago");
        
        // Service fails
        service.setHealthy(false);
        
        System.out.println("Sending requests:");
        for (int i = 1; i <= 4; i++) {
            try {
                String result = breaker.execute(() -> service.call());
                System.out.println("  Request " + i + ": ✓ " + result);
                
            } catch (CircuitBreaker.CircuitBreakerOpenException e) {
                // Fallback to cache
                String cached = cache.get("data");
                System.out.println("  Request " + i + ": ✗ Circuit open → Using cache: " + cached);
                
            } catch (Exception e) {
                // First few failures before circuit opens
                String cached = cache.get("data");
                System.out.println("  Request " + i + ": ✗ Service failed → Using cache: " + cached);
            }
        }
        
        System.out.println("\n" + breaker.getStats());
        System.out.println("\nResult: Graceful degradation with cached data");
        System.out.println("Benefit: Users get stale data instead of errors");
    }
    
    // Mock service for testing
    static class MockService {
        private boolean healthy = true;
        private int latency = 0;
        
        public String call() throws Exception {
            if (latency > 0) {
                Thread.sleep(latency);
            }
            
            if (!healthy) {
                throw new Exception("Service unavailable");
            }
            
            return "Success";
        }
        
        public void setHealthy(boolean healthy) {
            this.healthy = healthy;
        }
        
        public void setLatency(int latency) {
            this.latency = latency;
        }
    }
    
    // Mock cache for testing
    static class MockCache {
        private final java.util.HashMap<String, String> cache = new java.util.HashMap<>();
        
        public void put(String key, String value) {
            cache.put(key, value);
        }
        
        public String get(String key) {
            return cache.get(key);
        }
    }
}
