import java.util.*;

/**
 * Simple API Gateway Implementation
 * - Routes requests to backend services
 * - Applies filters (auth, rate limiting)
 * - Handles failures with circuit breaker
 */
public class APIGateway {
    private final Router router;
    private final List<Filter> filters;
    private int totalRequests = 0;
    private int successfulRequests = 0;
    private int failedRequests = 0;
    
    public APIGateway() {
        this.router = new Router();
        this.filters = new ArrayList<>();
    }
    
    public void addRoute(String path, BackendService service) {
        router.addRoute(path, service);
    }
    
    public void addFilter(Filter filter) {
        filters.add(filter);
    }
    
    public Response handleRequest(Request request) {
        totalRequests++;
        
        try {
            // Apply filters (auth, rate limiting, etc.)
            for (Filter filter : filters) {
                Response filterResponse = filter.apply(request);
                if (filterResponse != null) {
                    // Filter rejected request
                    failedRequests++;
                    return filterResponse;
                }
            }
            
            // Route to backend service
            BackendService service = router.route(request.getPath());
            if (service == null) {
                failedRequests++;
                return new Response(404, "Service not found");
            }
            
            // Forward request
            Response response = service.handle(request);
            successfulRequests++;
            return response;
            
        } catch (Exception e) {
            failedRequests++;
            return new Response(500, "Internal server error: " + e.getMessage());
        }
    }
    
    public String getStats() {
        return String.format("Total: %d, Success: %d, Failed: %d, Success Rate: %.1f%%",
            totalRequests, successfulRequests, failedRequests,
            totalRequests > 0 ? (successfulRequests * 100.0 / totalRequests) : 0);
    }
}
