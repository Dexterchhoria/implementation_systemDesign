import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Base62 URL Shortener
 * - Uses auto-increment ID + Base62 encoding
 * - No collisions (guaranteed unique)
 * - Simple and fast
 * - Most common approach
 */
public class Base62Shortener implements URLShortener {
    private final AtomicLong idCounter;
    private final Map<String, String> shortToLong;
    private final Map<String, String> longToShort;
    private int totalShortened = 0;
    private int totalExpanded = 0;
    
    public Base62Shortener() {
        this(1); // Start from 1
    }
    
    public Base62Shortener(long startId) {
        this.idCounter = new AtomicLong(startId);
        this.shortToLong = new HashMap<>();
        this.longToShort = new HashMap<>();
    }
    
    @Override
    public String shorten(String longUrl) {
        // Check if already shortened
        if (longToShort.containsKey(longUrl)) {
            return longToShort.get(longUrl);
        }
        
        // Generate new short code
        long id = idCounter.getAndIncrement();
        String shortCode = Base62Encoder.encode(id);
        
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
        return String.format("Total shortened: %d, Total expanded: %d, Current ID: %d",
            totalShortened, totalExpanded, idCounter.get() - 1);
    }
}
