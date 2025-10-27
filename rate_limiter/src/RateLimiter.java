public interface RateLimiter {
    /**
     * Check if a request should be allowed for the given user
     * @param userId The user identifier
     * @return true if request is allowed, false if rate limit exceeded
     */
    boolean allowRequest(String userId);
}
