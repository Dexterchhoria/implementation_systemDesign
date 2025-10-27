import java.util.*;

/**
 * Authentication filter
 * Validates JWT tokens or API keys
 */
public class AuthFilter implements Filter {
    private final Set<String> validTokens;
    private int rejectedRequests = 0;
    
    public AuthFilter() {
        this.validTokens = new HashSet<>();
        // Add some valid tokens for demo
        validTokens.add("token-123");
        validTokens.add("token-456");
        validTokens.add("token-789");
    }
    
    @Override
    public Response apply(Request request) {
        String token = request.getHeader("Authorization");
        
        if (token == null || token.isEmpty()) {
            rejectedRequests++;
            return new Response(401, "Missing authorization token");
        }
        
        if (!validTokens.contains(token)) {
            rejectedRequests++;
            return new Response(401, "Invalid authorization token");
        }
        
        // Token valid, proceed
        return null;
    }
    
    public int getRejectedRequests() {
        return rejectedRequests;
    }
}
