import java.util.*;

/**
 * Routes requests to appropriate backend services
 */
public class Router {
    private final Map<String, BackendService> routes;
    
    public Router() {
        this.routes = new HashMap<>();
    }
    
    public void addRoute(String pathPrefix, BackendService service) {
        routes.put(pathPrefix, service);
    }
    
    public BackendService route(String path) {
        // Find matching route (longest prefix match)
        String longestMatch = null;
        for (String prefix : routes.keySet()) {
            if (path.startsWith(prefix)) {
                if (longestMatch == null || prefix.length() > longestMatch.length()) {
                    longestMatch = prefix;
                }
            }
        }
        
        return longestMatch != null ? routes.get(longestMatch) : null;
    }
}
