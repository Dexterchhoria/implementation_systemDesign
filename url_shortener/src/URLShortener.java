/**
 * URL Shortener interface
 */
public interface URLShortener {
    /**
     * Shorten a long URL
     * @param longUrl The long URL to shorten
     * @return Short code
     */
    String shorten(String longUrl);
    
    /**
     * Expand a short code to original URL
     * @param shortCode The short code
     * @return Original long URL, or null if not found
     */
    String expand(String shortCode);
    
    /**
     * Get statistics
     * @return Statistics string
     */
    String getStats();
}
