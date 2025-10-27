import java.util.BitSet;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Bloom Filter Implementation
 * - Probabilistic data structure
 * - Space-efficient membership testing
 * - False positives possible, false negatives impossible
 */
public class BloomFilter {
    private final BitSet bitSet;
    private final int size;
    private final int numHashFunctions;
    private final MessageDigest md;
    private int itemCount = 0;
    private int falsePositives = 0;
    
    public BloomFilter(int expectedItems, double falsePositiveRate) {
        // Calculate optimal size and hash functions
        this.size = optimalSize(expectedItems, falsePositiveRate);
        this.numHashFunctions = optimalHashFunctions(size, expectedItems);
        this.bitSet = new BitSet(size);
        
        try {
            this.md = MessageDigest.getInstance("MD5");
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("MD5 not available", e);
        }
    }
    
    /**
     * Add an item to the filter
     */
    public void add(String item) {
        for (int i = 0; i < numHashFunctions; i++) {
            int hash = hash(item, i);
            bitSet.set(hash);
        }
        itemCount++;
    }
    
    /**
     * Check if item might be in the set
     * @return true if possibly present, false if definitely not present
     */
    public boolean mightContain(String item) {
        for (int i = 0; i < numHashFunctions; i++) {
            int hash = hash(item, i);
            if (!bitSet.get(hash)) {
                return false; // Definitely not present
            }
        }
        return true; // Possibly present (might be false positive)
    }
    
    /**
     * Calculate hash for item with seed
     */
    private int hash(String item, int seed) {
        md.reset();
        md.update((item + seed).getBytes());
        byte[] digest = md.digest();
        
        // Convert first 4 bytes to int
        int hash = 0;
        for (int i = 0; i < 4; i++) {
            hash = (hash << 8) | (digest[i] & 0xFF);
        }
        
        return Math.abs(hash % size);
    }
    
    /**
     * Calculate optimal bit array size
     * m = -(n * ln(p)) / (ln(2)^2)
     */
    private int optimalSize(int n, double p) {
        return (int) Math.ceil(-(n * Math.log(p)) / Math.pow(Math.log(2), 2));
    }
    
    /**
     * Calculate optimal number of hash functions
     * k = (m/n) * ln(2)
     */
    private int optimalHashFunctions(int m, int n) {
        return Math.max(1, (int) Math.round((double) m / n * Math.log(2)));
    }
    
    /**
     * Calculate current false positive probability
     */
    public double getFalsePositiveProbability() {
        double bitsSet = bitSet.cardinality();
        double probability = Math.pow(bitsSet / size, numHashFunctions);
        return probability;
    }
    
    /**
     * Get statistics
     */
    public String getStats() {
        return String.format(
            "Size: %d bits, Hash functions: %d, Items: %d, Bits set: %d (%.1f%%), FP rate: %.4f%%",
            size, numHashFunctions, itemCount, bitSet.cardinality(),
            (bitSet.cardinality() * 100.0 / size),
            getFalsePositiveProbability() * 100
        );
    }
    
    public int getSize() {
        return size;
    }
    
    public int getItemCount() {
        return itemCount;
    }
}
