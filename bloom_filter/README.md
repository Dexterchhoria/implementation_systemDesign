# Bloom Filter Implementation (Java)

## What is a Bloom Filter?

A Bloom Filter is a space-efficient probabilistic data structure that tests whether an element is a member of a set. Think of it as a super-compact way to answer "Have I seen this before?" with a small chance of being wrong.

**Key characteristic:** 
- **False positives possible**: Might say "yes" when answer is "no"
- **False negatives impossible**: Never says "no" when answer is "yes"

**Simple analogy:**
Imagine a bouncer at a club with a fuzzy memory. They might let in someone who wasn't invited (false positive), but they'll never turn away someone who was invited (no false negatives).

**Why do we need Bloom Filters?**
- **Space efficiency**: 10-100x smaller than hash sets
- **Fast lookups**: O(k) where k is number of hash functions
- **Scalability**: Handle billions of items with minimal memory
- **Privacy**: Don't store actual data, just fingerprints

**Real-world examples:**
- **Google Chrome**: Check if URL is malicious (safe browsing)
- **Medium**: Recommend articles you haven't read
- **Bitcoin**: Check if transaction exists before full lookup
- **Cassandra**: Avoid disk reads for non-existent data
- **Akamai**: Cache filtering at CDN edge

---

## How It Works

### 1. Basic Structure

**Components:**
- Bit array of size m (all bits initially 0)
- k hash functions
- Set of items to track

**Example:** m=10 bits, k=3 hash functions
```
Initial: [0 0 0 0 0 0 0 0 0 0]
```

### 2. Adding an Item

**Process:**
1. Hash item with k different hash functions
2. Set bits at those positions to 1

**Example:** Add "apple"
```
hash1("apple") = 2
hash2("apple") = 5
hash3("apple") = 8

Result: [0 0 1 0 0 1 0 0 1 0]
         ↑     ↑       ↑
```

### 3. Checking Membership

**Process:**
1. Hash item with same k hash functions
2. Check if ALL bits are set to 1
3. If any bit is 0 → definitely NOT in set
4. If all bits are 1 → MIGHT be in set

**Example:** Check "apple"
```
hash1("apple") = 2 → bit is 1 ✓
hash2("apple") = 5 → bit is 1 ✓
hash3("apple") = 8 → bit is 1 ✓

Result: Might be present (actually is)
```

**Example:** Check "banana"
```
hash1("banana") = 1 → bit is 0 ✗

Result: Definitely NOT present (stopped at first 0)
```

### 4. False Positives

**Why they happen:**
Multiple items can set the same bits

**Example:**
```
Add "apple":  sets bits [2, 5, 8]
Add "orange": sets bits [1, 5, 9]

Check "grape": hashes to [2, 5, 9]
All bits are 1 (set by apple and orange)
Result: False positive! (grape not added but filter says yes)
```

---

## Mathematical Analysis

### 1. Optimal Parameters

**Given:**
- n = expected number of items
- p = desired false positive rate

**Calculate:**
```
Optimal bit array size:
m = -(n × ln(p)) / (ln(2))²

Optimal hash functions:
k = (m/n) × ln(2)
```

**Example:**
```
n = 1,000,000 items
p = 0.01 (1% false positive rate)

m = -(1,000,000 × ln(0.01)) / (ln(2))²
  = 9,585,059 bits
  ≈ 1.2 MB

k = (9,585,059 / 1,000,000) × ln(2)
  ≈ 7 hash functions
```

### 2. Space Comparison

**Hash Set vs Bloom Filter:**

**Hash Set:**
```
1 million 64-bit integers
= 1,000,000 × 8 bytes
= 8 MB
```

**Bloom Filter (1% FP rate):**
```
= 1.2 MB (calculated above)
Space savings: 85%!
```

### 3. False Positive Rate

**Formula:**
```
FP rate = (1 - e^(-kn/m))^k

Where:
k = number of hash functions
n = number of items inserted
m = bit array size
```

**Example:**
```
m = 10,000 bits
k = 7 hash functions
n = 1,000 items

FP rate = (1 - e^(-7×1000/10000))^7
        = (1 - e^(-0.7))^7
        ≈ 0.01 (1%)
```

---

## Real-World Scenarios

### Scenario 1: Web Crawler (Avoid Duplicate URLs)

**Problem:**
- Crawl 1 billion web pages
- Need to track visited URLs
- Avoid re-crawling same page

**Traditional approach (Hash Set):**
```
1 billion URLs × 100 bytes average
= 100 GB memory
```

**Bloom Filter approach:**
```
1 billion items, 1% FP rate
= 1.2 GB memory
Savings: 98.8%!
```

**Trade-off:**
- 1% chance of skipping a page (false positive)
- Acceptable for web crawling
- Massive memory savings

---

### Scenario 2: Database Query Optimization (Cassandra)

**Problem:**
- Check if row exists before disk read
- Disk reads are expensive (10ms)
- Memory lookups are fast (0.001ms)

**Without Bloom Filter:**
```
Every query → Disk read
100 queries/sec × 10ms = 1 second of disk I/O
```

**With Bloom Filter:**
```
Query → Bloom filter (0.001ms)
If "definitely not present" → Skip disk read (90% of cases)
If "might be present" → Disk read (10% of cases)

Result: 10 queries/sec × 10ms = 0.1 second of disk I/O
Savings: 90% reduction in disk reads!
```

---

### Scenario 3: Malicious URL Detection (Google Safe Browsing)

**Problem:**
- 1 million malicious URLs
- Check every URL user visits
- Can't send every URL to server (privacy)

**Solution: Local Bloom Filter**
```
Download Bloom filter (1.2 MB)
Store locally in browser

User visits URL:
1. Check Bloom filter (instant)
2. If "definitely safe" → Allow
3. If "might be malicious" → Ask server (rare)

Result:
- 99% of checks are local (fast, private)
- 1% false positives require server check
- Acceptable trade-off
```

---

### Scenario 4: Content Recommendation (Medium)

**Problem:**
- Recommend articles user hasn't read
- User has read 10,000 articles
- 1 million articles in database

**Without Bloom Filter:**
```
Store 10,000 article IDs per user
= 10,000 × 8 bytes = 80 KB per user
× 100 million users = 8 TB
```

**With Bloom Filter:**
```
Bloom filter per user (1% FP rate)
= 12 KB per user
× 100 million users = 1.2 TB
Savings: 85%!
```

**Trade-off:**
- 1% chance of not recommending an unread article
- Acceptable for recommendations

---

## Variants and Extensions

### 1. Counting Bloom Filter

**Problem:** Standard Bloom filter can't delete items

**Solution:** Use counters instead of bits
```
Standard: [0 1 1 0 1]
Counting: [0 2 1 0 3]
```

**Operations:**
- Add: Increment counters
- Remove: Decrement counters
- Check: All counters > 0?

**Trade-off:** 4x more space (4 bits per counter)

---

### 2. Scalable Bloom Filter

**Problem:** Fixed size, can't grow

**Solution:** Chain multiple Bloom filters
```
Filter 1 (full) → Filter 2 (full) → Filter 3 (active)
```

**Check:** Query all filters, return true if any says yes

---

### 3. Cuckoo Filter

**Improvement over Bloom Filter:**
- Supports deletion
- Better space efficiency
- Faster lookups

**Trade-off:** More complex implementation

---

## Comparison with Alternatives

### Bloom Filter vs Hash Set

| Feature | Bloom Filter | Hash Set |
|---------|-------------|----------|
| Space | 1-2 MB | 8 MB |
| Lookup | O(k) | O(1) |
| False positives | Yes (1%) | No |
| False negatives | No | No |
| Deletion | No | Yes |
| Use case | Approximate membership | Exact membership |

### Bloom Filter vs Cuckoo Filter

| Feature | Bloom Filter | Cuckoo Filter |
|---------|-------------|---------------|
| Space | Better | Good |
| Deletion | No | Yes |
| Lookup | O(k) | O(1) |
| Complexity | Simple | Complex |

---

## When to Use Bloom Filters

### ✅ Good Use Cases

1. **Large datasets with memory constraints**
   - Billions of items
   - Limited RAM

2. **Acceptable false positive rate**
   - Can tolerate 1-5% errors
   - False positives have low cost

3. **Read-heavy workloads**
   - Frequent lookups
   - Rare additions

4. **Negative lookups are common**
   - Most queries are "not present"
   - Bloom filter eliminates expensive checks

### ❌ Bad Use Cases

1. **Need exact results**
   - Financial transactions
   - Security-critical decisions

2. **Need to delete items**
   - Use Counting Bloom Filter or Cuckoo Filter

3. **Small datasets**
   - Hash set is simpler and exact

4. **High false positive cost**
   - False positives trigger expensive operations

---

## Performance Characteristics

| Operation | Time Complexity | Space Complexity |
|-----------|----------------|------------------|
| Add | O(k) | O(m) |
| Check | O(k) | O(m) |
| Space per item | ~10 bits | - |

Where:
- k = number of hash functions (typically 5-10)
- m = bit array size
- n = number of items

**Typical values:**
- 1% FP rate: ~10 bits per item
- 0.1% FP rate: ~15 bits per item
- 0.01% FP rate: ~20 bits per item

---

## Common Pitfalls

### 1. Wrong Size Calculation
```java
// BAD: Guessing size
BloomFilter filter = new BloomFilter(1000); // Random size

// GOOD: Calculate based on expected items and FP rate
BloomFilter filter = new BloomFilter(1000000, 0.01);
```

### 2. Too Many Items
```java
// BAD: Adding more items than expected
BloomFilter filter = new BloomFilter(1000, 0.01);
for (int i = 0; i < 10000; i++) { // 10x more!
    filter.add("item" + i);
}
// FP rate increases to ~60%!
```

### 3. Not Handling False Positives
```java
// BAD: Treating Bloom filter as exact
if (filter.mightContain(url)) {
    return "Already crawled"; // Might be wrong!
}

// GOOD: Verify on false positive
if (filter.mightContain(url)) {
    if (database.contains(url)) { // Double-check
        return "Already crawled";
    }
}
```

---

## Project Structure

```
bloom_filter/
├── src/
│   ├── BloomFilter.java
│   ├── CountingBloomFilter.java
│   └── BloomFilterDemo.java
└── README.md
```

---

## Usage

```java
// Create Bloom filter for 1M items with 1% FP rate
BloomFilter filter = new BloomFilter(1_000_000, 0.01);

// Add items
filter.add("user@example.com");
filter.add("admin@example.com");

// Check membership
if (filter.mightContain("user@example.com")) {
    System.out.println("Might be present");
}

if (!filter.mightContain("unknown@example.com")) {
    System.out.println("Definitely not present");
}
```

---

## Interview Tips

**Common questions:**

1. **"What is a Bloom Filter?"**
   - Probabilistic data structure for membership testing
   - Space-efficient (10x smaller than hash set)
   - False positives possible, false negatives impossible

2. **"When would you use a Bloom Filter?"**
   - Large datasets with memory constraints
   - Acceptable false positive rate
   - Negative lookups are common
   - Examples: web crawler, database optimization, malicious URL detection

3. **"What's the trade-off?"**
   - Space savings vs accuracy
   - 1% FP rate: 85% space savings
   - Can't delete items (use Counting Bloom Filter)

4. **"How do you calculate the size?"**
   - m = -(n × ln(p)) / (ln(2))²
   - n = expected items
   - p = desired FP rate
   - Example: 1M items, 1% FP → 1.2 MB

5. **"What happens if you add more items than expected?"**
   - False positive rate increases
   - Bit array fills up
   - Solution: Use Scalable Bloom Filter

6. **"Bloom Filter vs Hash Set?"**
   - Bloom: Space-efficient, approximate, no deletion
   - Hash Set: Exact, more space, supports deletion
   - Use Bloom when space matters and FP acceptable

**Key concepts to mention:**
- Probabilistic data structure
- False positives vs false negatives
- Space-time trade-off
- Hash functions and bit array
- Real-world examples (Chrome, Cassandra, Medium)
- Mathematical formulas (optional but impressive)
