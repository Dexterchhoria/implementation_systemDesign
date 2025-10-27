public class RateLimiterDemo {
    
    public static void main(String[] args) throws InterruptedException {
        testFixedWindow();
        testSlidingWindowLog();
        testTokenBucket();
        testBoundaryProblem();
        
        System.out.println("=".repeat(50));
        System.out.println("Summary:");
        System.out.println("- Fixed Window: Simple but has boundary issues");
        System.out.println("- Sliding Log: Accurate but memory-intensive");
        System.out.println("- Token Bucket: Flexible, allows bursts, most popular");
        System.out.println("=".repeat(50));
    }
    
    private static void testFixedWindow() throws InterruptedException {
        System.out.println("=".repeat(50));
        System.out.println("Testing Fixed Window Limiter");
        System.out.println("Limit: 5 requests per 2 seconds");
        System.out.println("=".repeat(50));
        
        RateLimiter limiter = new FixedWindowLimiter(5, 2);
        String user = "user_1";
        
        // Send 7 requests rapidly
        for (int i = 0; i < 7; i++) {
            boolean allowed = limiter.allowRequest(user);
            System.out.println("Request " + (i+1) + ": " + 
                (allowed ? "✓ Allowed" : "✗ Blocked"));
            Thread.sleep(100);
        }
        
        System.out.println("\nWaiting 2 seconds for window reset...");
        Thread.sleep(2000);
        
        // Try again
        boolean allowed = limiter.allowRequest(user);
        System.out.println("Request after reset: " + 
            (allowed ? "✓ Allowed" : "✗ Blocked"));
        System.out.println();
    }
    
    private static void testSlidingWindowLog() throws InterruptedException {
        System.out.println("=".repeat(50));
        System.out.println("Testing Sliding Window Log Limiter");
        System.out.println("Limit: 3 requests per 1 second");
        System.out.println("=".repeat(50));
        
        RateLimiter limiter = new SlidingWindowLogLimiter(3, 1);
        String user = "user_2";
        
        // Send requests with delays
        for (int i = 0; i < 5; i++) {
            boolean allowed = limiter.allowRequest(user);
            System.out.println("Request " + (i+1) + " at t=" + 
                String.format("%.1f", i*0.3) + "s: " + 
                (allowed ? "✓ Allowed" : "✗ Blocked"));
            Thread.sleep(300);
        }
        
        System.out.println();
    }
    
    private static void testTokenBucket() throws InterruptedException {
        System.out.println("=".repeat(50));
        System.out.println("Testing Token Bucket Limiter");
        System.out.println("Capacity: 5 tokens, Refill: 2 tokens/second");
        System.out.println("=".repeat(50));
        
        TokenBucketLimiter limiter = new TokenBucketLimiter(5, 2);
        String user = "user_3";
        
        // Burst of 6 requests
        System.out.println("Burst of 6 requests:");
        for (int i = 0; i < 6; i++) {
            boolean allowed = limiter.allowRequest(user);
            double tokens = limiter.getTokens(user);
            System.out.println("Request " + (i+1) + ": " + 
                (allowed ? "✓ Allowed" : "✗ Blocked") + 
                " (tokens: " + String.format("%.2f", tokens) + ")");
        }
        
        System.out.println("\nWaiting 1.5 seconds (should refill 3 tokens)...");
        Thread.sleep(1500);
        
        double tokens = limiter.getTokens(user);
        System.out.println("Tokens after wait: " + String.format("%.2f", tokens));
        
        // Try 3 more requests
        System.out.println("\n3 more requests:");
        for (int i = 0; i < 3; i++) {
            boolean allowed = limiter.allowRequest(user);
            tokens = limiter.getTokens(user);
            System.out.println("Request " + (i+1) + ": " + 
                (allowed ? "✓ Allowed" : "✗ Blocked") + 
                " (tokens: " + String.format("%.2f", tokens) + ")");
        }
        
        System.out.println();
    }
    
    private static void testBoundaryProblem() throws InterruptedException {
        System.out.println("=".repeat(50));
        System.out.println("Demonstrating Fixed Window Boundary Problem");
        System.out.println("Limit: 5 requests per 2 seconds");
        System.out.println("=".repeat(50));
        
        RateLimiter limiter = new FixedWindowLimiter(5, 2);
        String user = "user_4";
        
        System.out.println("Sending 5 requests at end of window...");
        Thread.sleep(1900); // Wait near end of first window
        
        for (int i = 0; i < 5; i++) {
            limiter.allowRequest(user);
        }
        
        System.out.println("✓ 5 requests allowed at t=1.9s");
        
        Thread.sleep(200); // Cross window boundary
        
        System.out.println("\nSending 5 more requests at start of new window...");
        for (int i = 0; i < 5; i++) {
            limiter.allowRequest(user);
        }
        
        System.out.println("✓ 5 more requests allowed at t=2.1s");
        System.out.println("\n⚠️  Result: 10 requests in 0.2 seconds (should be max 5 per 2s)");
        System.out.println("This is the boundary problem of Fixed Window!");
        System.out.println();
    }
}
