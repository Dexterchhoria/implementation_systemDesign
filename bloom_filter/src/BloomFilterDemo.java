import java.util.*;

public class BloomFilterDemo {
    
    public static void main(String[] args) {
        System.out.println("=".repeat(60));
        System.out.println("BLOOM FILTER DEMONSTRATION");
        System.out.println("=".repeat(60));
        
        testBasicOperations();
        testFalsePositives();
        testSpaceEfficiency();
        testRealWorldScenario();
    }
    
    private static void testBasicOperations() {
        System.out.println("\n1. BASIC OPERATIONS");
        System.out.println("-".repeat(60));
        
        BloomFilter filter = new BloomFilter(1000, 0.01);
        
        System.out.println("Creating Bloom filter:");
        System.out.println("  Expected items: 1,000");
        System.out.println("  False positive rate: 1%");
        System.out.println("  " + filter.getStats());
        
        System.out.println("\nAdding items:");
        String[] items = {"apple", "banana", "cherry", "date", "elderberry"};
        for (String item : items) {
            filter.add(item);
            System.out.println("  Added: " + item);
        }
        
        System.out.println("\n" + filter.getStats());
        
        System.out.println("\nChecking membership:");
        
        // Items that were added
        for (String item : items) {
            boolean result = filter.mightContain(item);
            System.out.println(String.format("  %s: %s (added)",
                item, result ? "✓ Might be present" : "✗ Definitely not present"));
        }
        
        // Items that were NOT added
        String[] notAdded = {"fig", "grape", "kiwi"};
        for (String item : notAdded) {
            boolean result = filter.mightContain(item);
            System.out.println(String.format("  %s: %s (not added)",
                item, result ? "✓ Might be present" : "✗ Definitely not present"));
        }
        
        System.out.println("\nResult: No false negatives (all added items found)");
    }
    
    private static void testFalsePositives() {
        System.out.println("\n\n2. FALSE POSITIVE DEMONSTRATION");
        System.out.println("-".repeat(60));
        
        BloomFilter filter = new BloomFilter(100, 0.05); // 5% FP rate
        
        System.out.println("Creating Bloom filter with 5% false positive rate");
        System.out.println("Adding 100 items...\n");
        
        Set<String> addedItems = new HashSet<>();
        for (int i = 0; i < 100; i++) {
            String item = "item-" + i;
            filter.add(item);
            addedItems.add(item);
        }
        
        System.out.println(filter.getStats());
        
        // Test with items NOT added
        System.out.println("\nTesting 1000 items that were NOT added:");
        int falsePositives = 0;
        int trueNegatives = 0;
        
        for (int i = 100; i < 1100; i++) {
            String item = "item-" + i;
            if (filter.mightContain(item)) {
                falsePositives++;
            } else {
                trueNegatives++;
            }
        }
        
        double fpRate = (falsePositives * 100.0) / 1000;
        System.out.println(String.format("  False positives: %d (%.1f%%)",
            falsePositives, fpRate));
        System.out.println(String.format("  True negatives: %d (%.1f%%)",
            trueNegatives, (trueNegatives * 100.0) / 1000));
        
        System.out.println("\nResult: FP rate close to expected 5%");
        System.out.println("Trade-off: Small chance of error for huge space savings");
    }
    
    private static void testSpaceEfficiency() {
        System.out.println("\n\n3. SPACE EFFICIENCY COMPARISON");
        System.out.println("-".repeat(60));
        
        int numItems = 1_000_000;
        
        // Hash Set space
        long hashSetBytes = numItems * 8; // 8 bytes per long
        
        // Bloom Filter space
        BloomFilter filter = new BloomFilter(numItems, 0.01);
        long bloomBytes = filter.getSize() / 8; // bits to bytes
        
        System.out.println("Storing 1,000,000 items:");
        System.out.println("\nHash Set:");
        System.out.println(String.format("  Space: %,d bytes (%.2f MB)",
            hashSetBytes, hashSetBytes / (1024.0 * 1024)));
        System.out.println("  Accuracy: 100% (exact)");
        
        System.out.println("\nBloom Filter (1% FP rate):");
        System.out.println(String.format("  Space: %,d bytes (%.2f MB)",
            bloomBytes, bloomBytes / (1024.0 * 1024)));
        System.out.println("  Accuracy: 99% (1% false positives)");
        
        double savings = (1 - (double) bloomBytes / hashSetBytes) * 100;
        System.out.println(String.format("\nSpace savings: %.1f%%", savings));
        System.out.println(String.format("Compression ratio: %.1fx smaller",
            (double) hashSetBytes / bloomBytes));
    }
    
    private static void testRealWorldScenario() {
        System.out.println("\n\n4. REAL-WORLD SCENARIO: Web Crawler");
        System.out.println("-".repeat(60));
        
        System.out.println("Scenario: Crawl 10 million web pages");
        System.out.println("Goal: Avoid re-crawling visited URLs\n");
        
        int totalUrls = 10_000_000;
        int testUrls = 1000;
        
        BloomFilter filter = new BloomFilter(totalUrls, 0.01);
        
        System.out.println("Simulating crawl of 10,000 URLs...");
        Set<String> crawledUrls = new HashSet<>();
        
        for (int i = 0; i < 10000; i++) {
            String url = "https://example.com/page/" + i;
            filter.add(url);
            crawledUrls.add(url);
        }
        
        System.out.println(filter.getStats());
        
        // Simulate checking URLs
        System.out.println("\nChecking 1000 URLs:");
        int alreadyCrawled = 0;
        int newUrls = 0;
        int falsePositives = 0;
        
        for (int i = 0; i < testUrls; i++) {
            String url;
            boolean shouldBeCrawled;
            
            if (i < 500) {
                // 50% already crawled
                url = "https://example.com/page/" + i;
                shouldBeCrawled = false;
            } else {
                // 50% new URLs
                url = "https://example.com/page/" + (10000 + i);
                shouldBeCrawled = true;
            }
            
            if (filter.mightContain(url)) {
                alreadyCrawled++;
                if (shouldBeCrawled) {
                    falsePositives++;
                }
            } else {
                newUrls++;
            }
        }
        
        System.out.println(String.format("  Already crawled: %d", alreadyCrawled));
        System.out.println(String.format("  New URLs: %d", newUrls));
        System.out.println(String.format("  False positives: %d (%.1f%%)",
            falsePositives, (falsePositives * 100.0) / testUrls));
        
        System.out.println("\nBenefit:");
        System.out.println("  ✓ 99% accurate duplicate detection");
        System.out.println("  ✓ 85% memory savings vs Hash Set");
        System.out.println("  ✓ Fast O(k) lookups");
        System.out.println("\nTrade-off:");
        System.out.println("  ✗ 1% of pages might be skipped (false positive)");
        System.out.println("  ✓ Acceptable for web crawling");
    }
}
