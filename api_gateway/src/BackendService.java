/**
 * Backend service interface
 */
public interface BackendService {
    Response handle(Request request);
    String getName();
}
