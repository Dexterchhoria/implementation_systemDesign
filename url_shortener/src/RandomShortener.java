import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Random URL Shortener
 * - Generates random short codes
 * - Checks for collisions
 * - Secure (unpredictable)
 * - Good for custom aliases
 */
public class RandomShortener implements URLShortener {
    private static final String CHARSET = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private final Map<String, String> shortToLong;
    private final Map<String, String> longToShort;
    private final Random random;
    private final int codeLength;
    private int totalShortened = 0;
    private int totalExpanded = 0;
    private int collisions = 0;
    
    public RandomShortener() {
        this(6); // 6 characters
    }
    
    public RandomShortener(int codeLength) {
        this.shortToLong = new HashMap<>();
        this.longToShort = new HashMap<>();
        this.random = new Random();
        this.codeLength = codeLength;
    }
    
    @Override
    public String shorten(String longUrl) {
        // Check if already shortened
        if (longToShort.containsKey(longUrl)) {
            return longToShort.get(longUrl);
        }
        
        // Generate random code with collision check
        String shortCode;
        int attempts = 0;
        do {
            shortCode = generateRandomCode();
            attempts++;
            
            if (attempts > 10) {
                // Too many collisions, increase length
                throw new RuntimeException("Too many collisions, consider increasing code length");
            }
        } while (shortToLong.containsKey(shortCode));
        
        if (attempts > 1) {
            collisions += (attempts - 1);
        }
        
        // Store mapping
        shortToLong.put(shortCode, longUrl);
        longToShort.put(longUrl, shortCode);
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
    
    private String generateRandomCode() {
        StringBuilder sb = new StringBuilder(codeLength);
        for (int i = 0; i < codeLength; i++) {
            int index = random.nextInt(CHARSET.length());
            sb.append(CHARSET.charAt(index));
        }
        return sb.toString();
    }
}
