import java.util.*;

/**
 * HTTP Request representation
 */
public class Request {
    private final String method;
    private final String path;
    private final Map<String, String> headers;
    private final String body;
    
    public Request(String method, String path) {
        this(method, path, new HashMap<>(), "");
    }
    
    public Request(String method, String path, Map<String, String> headers, String body) {
        this.method = method;
        this.path = path;
        this.headers = headers;
        this.body = body;
    }
    
    public String getMethod() {
        return method;
    }
    
    public String getPath() {
        return path;
    }
    
    public Map<String, String> getHeaders() {
        return headers;
    }
    
    public String getHeader(String name) {
        return headers.get(name);
    }
    
    public String getBody() {
        return body;
    }
    
    @Override
    public String toString() {
        return String.format("%s %s", method, path);
    }
}
