public class URLShortenerDemo {
    
    public static void main(String[] args) {
        System.out.println("=".repeat(60));
        System.out.println("URL SHORTENER DEMONSTRATION");
        System.out.println("=".repeat(60));
        
        testBase62Encoding();
        testBase62Shortener();
        testHashBasedShortener();
        testRandomShortener();
        compareApproaches();
    }
    
    private static void testBase62Encoding() {
        System.out.println("\n1. BASE62 ENCODING");
        System.out.println("-".repeat(60));
        
        System.out.println("Charset: 0-9, a-z, A-Z (62 characters)");
        System.out.println("\nEncoding examples:");
        
        long[] numbers = {1, 62, 125, 1000, 1000000};
        for (long num : numbers) {
            String encoded = Base62Encoder.encode(num);
            long decoded = Base62Encoder.decode(encoded);
            System.out.println(String.format("  %d → \"%s\" → %d", num, encoded, decoded));
        }
        
        System.out.println("\nCapacity calculation:");
        for (int len = 6; len <= 8; len++) {
            long max = Base62Encoder.maxUrls(len);
            System.out.println(String.format("  %d chars = 62^%d = %,d URLs", 
                len, len, max));
        }
    }
    
    private static void testBase62Shortener() {
        System.out.println("\n\n2. BASE62 SHORTENER (Auto-increment)");
        System.out.println("-".repeat(60));
        
        URLShortener shortener = new Base62Shortener();
        
        String[] urls = {
            "https://www.example.com/products/category/electronics",
            "https://www.github.com/user/repository/issues/123",
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ"
        };
        
        System.out.println("Shortening URLs:");
        for (int i = 0; i < urls.length; i++) {
            String shortCode = shortener.shorten(urls[i]);
            System.out.println(String.format("\n%d. Long:  %s", i+1, urls[i]));
            System.out.println(String.format("   Short: https://short.ly/%s", shortCode));
        }
        
        System.out.println("\n\nExpanding short codes:");
        String code = shortener.shorten(urls[0]);
        String expanded = shortener.expand(code);
        System.out.println(String.format("  %s → %s", code, 
            expanded.substring(0, Math.min(50, expanded.length())) + "..."));
        
        System.out.println("\n" + shortener.getStats());
        
        System.out.println("\nPros:");
        System.out.println("  ✓ No collisions (guaranteed unique)");
        System.out.println("  ✓ Simple and fast");
        System.out.println("  ✓ Predictable length");
        
        System.out.println("\nCons:");
        System.out.println("  ✗ Sequential (predictable)");
        System.out.println("  ✗ Requires centralized ID generator");
    }
    
    private static void testHashBasedShortener() {
        System.out.println("\n\n3. HASH-BASED SHORTENER (MD5)");
        System.out.println("-".repeat(60));
        
        URLShortener shortener = new HashBasedShortener(7);
        
        String url = "https://www.example.com/products/category/electronics";
        
        System.out.println("Shortening same URL multiple times:");
        System.out.println("URL: " + url);
        
        for (int i = 1; i <= 3; i++) {
            String shortCode = shortener.shorten(url);
            System.out.println(String.format("  Attempt %d: %s", i, shortCode));
        }
        
        System.out.println("\nResult: Same URL always gets same short code (idempotent)");
        
        System.out.println("\n" + shortener.getStats());
        
        System.out.println("\nPros:");
        System.out.println("  ✓ Idempotent (same URL → same code)");
        System.out.println("  ✓ Fast generation");
        
        System.out.println("\nCons:");
        System.out.println("  ✗ Collision possible (birthday paradox)");
        System.out.println("  ✗ Predictable (security concern)");
    }
    
    private static void testRandomShortener() {
        System.out.println("\n\n4. RANDOM SHORTENER");
        System.out.println("-".repeat(60));
        
        URLShortener shortener = new RandomShortener(6);
        
        String url = "https://www.example.com/products/category/electronics";
        
        System.out.println("Shortening same URL multiple times:");
        System.out.println("URL: " + url);
        
        for (int i = 1; i <= 3; i++) {
            String shortCode = shortener.shorten(url);
            System.out.println(String.format("  Attempt %d: %s", i, shortCode));
        }
        
        System.out.println("\nResult: Same URL gets same code (cached)");
        
        System.out.println("\nShortening different URLs:");
        String[] urls = {
            "https://www.google.com",
            "https://www.facebook.com",
            "https://www.twitter.com"
        };
        
        for (String u : urls) {
            String code = shortener.shorten(u);
            System.out.println(String.format("  %s → %s", 
                u.substring(8, Math.min(30, u.length())), code));
        }
        
        System.out.println("\n" + shortener.getStats());
        
        System.out.println("\nPros:");
        System.out.println("  ✓ Truly random (secure)");
        System.out.println("  ✓ No central coordination");
        
        System.out.println("\nCons:");
        System.out.println("  ✗ Collision probability increases with scale");
        System.out.println("  ✗ Requires DB lookup for collision check");
    }
    
    private static void compareApproaches() {
        System.out.println("\n\n5. PERFORMANCE COMPARISON");
        System.out.println("-".repeat(60));
        
        int numUrls = 1000;
        
        System.out.println(String.format("Shortening %,d URLs with each approach:\n", numUrls));
        
        // Base62
        URLShortener base62 = new Base62Shortener();
        long start = System.nanoTime();
        for (int i = 0; i < numUrls; i++) {
            base62.shorten("https://example.com/page/" + i);
        }
        long base62Time = System.nanoTime() - start;
        
        // Hash-based
        URLShortener hash = new HashBasedShortener();
        start = System.nanoTime();
        for (int i = 0; i < numUrls; i++) {
            hash.shorten("https://example.com/page/" + i);
        }
        long hashTime = System.nanoTime() - start;
        
        // Random
        URLShortener random = new RandomShortener();
        start = System.nanoTime();
        for (int i = 0; i < numUrls; i++) {
            random.shorten("https://example.com/page/" + i);
        }
        long randomTime = System.nanoTime() - start;
        
        System.out.println(String.format("Base62:  %,d ms", base62Time / 1_000_000));
        System.out.println(String.format("Hash:    %,d ms", hashTime / 1_000_000));
        System.out.println(String.format("Random:  %,d ms", randomTime / 1_000_000));
        
        System.out.println("\n" + base62.getStats());
        System.out.println(hash.getStats());
        System.out.println(random.getStats());
        
        System.out.println("\nRecommendation:");
        System.out.println("  • Simple apps: Base62 (fastest, no collisions)");
        System.out.println("  • Security-critical: Random (unpredictable)");
        System.out.println("  • Idempotent needs: Hash (same URL → same code)");
        System.out.println("  • Distributed systems: Snowflake ID + Base62");
    }
}
