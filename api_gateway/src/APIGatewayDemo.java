import java.util.*;

public class APIGatewayDemo {
    
    public static void main(String[] args) {
        System.out.println("=".repeat(60));
        System.out.println("API GATEWAY DEMONSTRATION");
        System.out.println("=".repeat(60));
        
        testBasicRouting();
        testAuthentication();
        testRateLimiting();
        testCompleteFlow();
    }
    
    private static void testBasicRouting() {
        System.out.println("\n1. BASIC ROUTING");
        System.out.println("-".repeat(60));
        
        APIGateway gateway = new APIGateway();
        
        // Register backend services
        gateway.addRoute("/api/users", new MockService("User Service"));
        gateway.addRoute("/api/orders", new MockService("Order Service"));
        gateway.addRoute("/api/products", new MockService("Product Service"));
        
        System.out.println("Registered routes:");
        System.out.println("  /api/users    → User Service");
        System.out.println("  /api/orders   → Order Service");
        System.out.println("  /api/products → Product Service");
        
        System.out.println("\nSending requests:");
        
        Request req1 = new Request("GET", "/api/users/123");
        Response res1 = gateway.handleRequest(req1);
        System.out.println("  " + req1 + " → " + res1);
        
        Request req2 = new Request("GET", "/api/orders/456");
        Response res2 = gateway.handleRequest(req2);
        System.out.println("  " + req2 + " → " + res2);
        
        Request req3 = new Request("GET", "/api/unknown");
        Response res3 = gateway.handleRequest(req3);
        System.out.println("  " + req3 + " → " + res3);
        
        System.out.println("\n" + gateway.getStats());
    }
    
    private static void testAuthentication() {
        System.out.println("\n\n2. AUTHENTICATION FILTER");
        System.out.println("-".repeat(60));
        
        APIGateway gateway = new APIGateway();
        gateway.addRoute("/api/users", new MockService("User Service"));
        
        // Add auth filter
        AuthFilter authFilter = new AuthFilter();
        gateway.addFilter(authFilter);
        
        System.out.println("Auth filter enabled (requires valid token)");
        System.out.println("\nSending requests:");
        
        // Without token
        Request req1 = new Request("GET", "/api/users/123");
        Response res1 = gateway.handleRequest(req1);
        System.out.println("  Without token: " + res1);
        
        // With invalid token
        Map<String, String> headers2 = new HashMap<>();
        headers2.put("Authorization", "invalid-token");
        Request req2 = new Request("GET", "/api/users/123", headers2, "");
        Response res2 = gateway.handleRequest(req2);
        System.out.println("  Invalid token: " + res2);
        
        // With valid token
        Map<String, String> headers3 = new HashMap<>();
        headers3.put("Authorization", "token-123");
        Request req3 = new Request("GET", "/api/users/123", headers3, "");
        Response res3 = gateway.handleRequest(req3);
        System.out.println("  Valid token:   " + res3);
        
        System.out.println("\n" + gateway.getStats());
        System.out.println("Auth filter rejected: " + authFilter.getRejectedRequests());
    }
    
    private static void testRateLimiting() {
        System.out.println("\n\n3. RATE LIMITING");
        System.out.println("-".repeat(60));
        
        APIGateway gateway = new APIGateway();
        gateway.addRoute("/api/users", new MockService("User Service"));
        
        // Add rate limit filter (3 requests per 5 seconds)
        RateLimitFilter rateLimitFilter = new RateLimitFilter(3, 5);
        gateway.addFilter(rateLimitFilter);
        
        System.out.println("Rate limit: 3 requests per 5 seconds");
        System.out.println("\nSending 5 requests rapidly:");
        
        Map<String, String> headers = new HashMap<>();
        headers.put("User-Id", "user-123");
        
        for (int i = 1; i <= 5; i++) {
            Request req = new Request("GET", "/api/users/" + i, headers, "");
            Response res = gateway.handleRequest(req);
            
            String status = res.isSuccess() ? "✓ Allowed" : "✗ Blocked";
            System.out.println(String.format("  Request %d: %s (%s)",
                i, status, res.getBody()));
        }
        
        System.out.println("\n" + gateway.getStats());
        System.out.println("Rate limiter rejected: " + rateLimitFilter.getRejectedRequests());
    }
    
    private static void testCompleteFlow() {
        System.out.println("\n\n4. COMPLETE FLOW (Auth + Rate Limiting + Routing)");
        System.out.println("-".repeat(60));
        
        APIGateway gateway = new APIGateway();
        
        // Register services
        gateway.addRoute("/api/users", new MockService("User Service"));
        gateway.addRoute("/api/orders", new MockService("Order Service"));
        
        // Add filters
        gateway.addFilter(new AuthFilter());
        gateway.addFilter(new RateLimitFilter(5, 10));
        
        System.out.println("Filters: Authentication + Rate Limiting");
        System.out.println("Routes: /api/users, /api/orders");
        System.out.println("\nSimulating various requests:");
        
        // Valid request
        Map<String, String> validHeaders = new HashMap<>();
        validHeaders.put("Authorization", "token-123");
        validHeaders.put("User-Id", "user-456");
        
        Request req1 = new Request("GET", "/api/users/1", validHeaders, "");
        Response res1 = gateway.handleRequest(req1);
        System.out.println("  Valid request:     " + res1);
        
        // No auth
        Request req2 = new Request("GET", "/api/users/2");
        Response res2 = gateway.handleRequest(req2);
        System.out.println("  No auth:           " + res2);
        
        // Invalid route
        Request req3 = new Request("GET", "/api/invalid", validHeaders, "");
        Response res3 = gateway.handleRequest(req3);
        System.out.println("  Invalid route:     " + res3);
        
        // Multiple valid requests
        System.out.println("\n  Sending 3 more valid requests:");
        for (int i = 0; i < 3; i++) {
            Request req = new Request("GET", "/api/orders/" + i, validHeaders, "");
            Response res = gateway.handleRequest(req);
            System.out.println("    Request " + (i+1) + ": " + res);
        }
        
        System.out.println("\n" + gateway.getStats());
        
        System.out.println("\nResult: Gateway successfully:");
        System.out.println("  ✓ Authenticated requests");
        System.out.println("  ✓ Applied rate limiting");
        System.out.println("  ✓ Routed to correct services");
        System.out.println("  ✓ Handled errors gracefully");
    }
    
    // Mock backend service
    static class MockService implements BackendService {
        private final String name;
        
        MockService(String name) {
            this.name = name;
        }
        
        @Override
        public Response handle(Request request) {
            return new Response(200, name + " handled: " + request.getPath());
        }
        
        @Override
        public String getName() {
            return name;
        }
    }
}
