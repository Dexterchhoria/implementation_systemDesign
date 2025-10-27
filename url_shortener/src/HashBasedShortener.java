import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.Map;

/**
 * Hash-based URL Shortener
 * - Uses MD5 hash of URL
 * - Same URL always gets same short code (idempotent)
 * - Collision possible but rare
 */
public class HashBasedShortener implements URLShortener {
    private final Map<String, String> shortToLong;
    private final int codeLength;
    private int totalShortened = 0;
    private int totalExpanded = 0;
    private int collisions = 0;
    
    public HashBasedShortener() {
        this(7); // 7 characters
    }
    
    public HashBasedShortener(int codeLength) {
        this.shortToLong = new HashMap<>();
        this.codeLength = codeLength;
    }
    
    @Override
    public String shorten(String longUrl) {
        String shortCode = generateHash(longUrl);
        
        // Check for collision
        if (shortToLong.containsKey(shortCode)) {
            String existingUrl = shortToLong.get(shortCode);
            if (!existingUrl.equals(longUrl)) {
                collisions++;
                // In production, retry with salt or use different approach
                shortCode = generateHash(longUrl + System.nanoTime());
            }
        }
        
        shortToLong.put(shortCode, longUrl);
        totalShortened++;
        
        return shortCode;
    }
    
    @Override
    public String expand(String shortCode) {
        totalExpanded++;
        return shortToLong.get(shortCode);
    }
    
    @Override
    public String getStats() {
        return String.format("Total shortened: %d, Total expanded: %d, Collisions: %d",
            totalShortened, totalExpanded, collisions);
    }
    
    private String generateHash(String url) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] hash = md.digest(url.getBytes());
            
            // Convert to Base62
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < codeLength && i < hash.length; i++) {
                int value = Math.abs(hash[i]) % 62;
                sb.append(Base62Encoder.encode(value));
            }
            
            return sb.toString().substring(0, Math.min(codeLength, sb.length()));
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("MD5 not available", e);
        }
    }
}
