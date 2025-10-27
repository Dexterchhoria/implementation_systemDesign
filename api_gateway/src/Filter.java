/**
 * Filter interface for request processing
 * Returns null if request should proceed, or Response to reject
 */
public interface Filter {
    Response apply(Request request);
}
