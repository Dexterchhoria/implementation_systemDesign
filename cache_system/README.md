# Cache System Implementation (Java)

## What is a Cache?

A cache is a high-speed data storage layer that stores a subset of data, typically transient in nature, so that future requests for that data are served faster than accessing the primary storage location.

Think of it like your brain's short-term memory - you remember frequently used information (your phone number) without looking it up every time.

**Why do we need caching?**
- **Performance**: Reduce latency from milliseconds to microseconds
- **Reduce load**: Decrease database queries by 80-90%
- **Cost savings**: Fewer database reads = lower infrastructure costs
- **Scalability**: Handle more users without scaling database
- **Availability**: Serve cached data even if database is down

**Real-world examples:**
- **CDN**: Cache static assets (images, CSS, JS) closer to users
- **Browser cache**: Store web pages locally
- **CPU cache**: L1, L2, L3 caches for faster memory access
- **Redis/Memcached**: Distributed caching for web applications
- **DNS cache**: Store domain-to-IP mappings

**Key metrics:**
- **Cache Hit**: Data found in cache (fast)
- **Cache Miss**: Data not in cache, fetch from source (slow)
- **Hit Rate**: hits / (hits + misses) × 100% (aim for 80%+)

---

## Cache Eviction Policies

When cache is full, which item should we remove? This is the eviction policy.

### 1. LRU (Least Recently Used)

**Strategy**: Remove the item that hasn't been accessed for the longest time.

**How it works:**
- Track access time for each item
- When cache is full, evict the oldest accessed item
- Most commonly used policy

**Example:**
```
Cache capacity: 3

Access: A → [A]
Access: B → [A, B]
Access: C → [A, B, C]
Access: A → [B, C, A] (A moved to front)
Access: D → [C, A, D] (B evicted - least recently used)
```

**Pros:**
- Good for most workloads
- Simple to understand
- Works well when recent items are likely to be accessed again

**Cons:**
- Doesn't consider access frequency
- Can evict frequently used items if not accessed recently

**When to use:** General-purpose caching (web pages, API responses, database queries)

---

### 2. LFU (Least Frequently Used)

**Strategy**: Remove the item with the lowest access count.

**How it works:**
- Track access frequency (count) for each item
- When cache is full, evict item with lowest count
- If tie, use LRU as tiebreaker

**Example:**
```
Cache capacity: 3

Access: A (count=1) → [A:1]
Access: B (count=1) → [A:1, B:1]
Access: C (count=1) → [A:1, B:1, C:1]
Access: A (count=2) → [A:2, B:1, C:1]
Access: A (count=3) → [A:3, B:1, C:1]
Access: D → [A:3, D:1, C:1] (B evicted - lowest frequency)
```

**Pros:**
- Keeps frequently accessed items
- Better for workloads with hot items
- Prevents cache pollution from one-time accesses

**Cons:**
- New items easily evicted (cold start problem)
- Stale items with high historical count stay too long
- More complex to implement

**When to use:** Content delivery (popular videos, trending articles), recommendation systems

---

### 3. FIFO (First In First Out)

**Strategy**: Remove the oldest item (first inserted).

**How it works:**
- Items stored in queue order
- When cache is full, evict the first item inserted
- Ignores access patterns completely

**Example:**
```
Cache capacity: 3

Insert: A → [A]
Insert: B → [A, B]
Insert: C → [A, B, C]
Insert: D → [B, C, D] (A evicted - first in)
Access: B (no effect on order)
Insert: E → [C, D, E] (B evicted - first in)
```

**Pros:**
- Simplest to implement
- Low overhead
- Predictable behavior

**Cons:**
- Ignores access patterns
- Poor hit rate compared to LRU/LFU
- Can evict frequently used items

**When to use:** Simple scenarios, logging buffers, when access patterns don't matter

---

### 4. Random Replacement

**Strategy**: Randomly select an item to evict.

**Pros:**
- Extremely simple
- No tracking overhead
- Surprisingly effective in some cases

**Cons:**
- Unpredictable
- Can evict hot items
- Lower hit rate than LRU/LFU

**When to use:** Prototyping, when simplicity is critical

---

## Comparison Table

| Policy | Hit Rate | Complexity | Memory Overhead | Best For |
|--------|----------|------------|-----------------|----------|
| LRU | High | Medium | O(n) | **General purpose** |
| LFU | Very High | High | O(n) | Hot items, CDN |
| FIFO | Low | Low | O(1) | Simple use cases |
| Random | Medium | Very Low | O(1) | Prototyping |

---

## Implementation Details

### LRU Cache Structure
- **HashMap**: O(1) lookup by key
- **Doubly Linked List**: O(1) move to front, O(1) remove from tail
- **Combined**: O(1) get, O(1) put

### LFU Cache Structure
- **HashMap**: O(1) lookup by key
- **Frequency Map**: Track items by frequency
- **Min Heap** or **Linked HashMap**: Find minimum frequency item
- **Combined**: O(1) get, O(log n) put (with heap)

---

## Project Structure

```
cache_system/
├── src/
│   ├── Cache.java (interface)
│   ├── LRUCache.java
│   ├── LFUCache.java
│   ├── FIFOCache.java
│   └── CacheDemo.java (examples)
└── README.md
```

---

## Usage

```java
// LRU Cache - Most common choice
Cache<String, String> cache = new LRUCache<>(3); // capacity = 3

cache.put("user:1", "Alice");
cache.put("user:2", "Bob");
cache.put("user:3", "Charlie");

String user = cache.get("user:1"); // "Alice" (cache hit)
cache.put("user:4", "David"); // "user:2" evicted (least recently used)
```

---

## Real-World Scenarios

### Scenario 1: Web Application Session Cache
**Requirements:**
- Store user sessions
- Recent sessions more likely to be accessed
- Capacity: 10,000 sessions

**Best Choice: LRU Cache**

**Why?**
- Recent users are more active
- Simple and efficient
- Standard choice for session management

---

### Scenario 2: Video Streaming Platform (YouTube)
**Requirements:**
- Cache popular videos
- Some videos watched millions of times
- Capacity: 1000 videos

**Best Choice: LFU Cache**

**Why?**
- Viral videos should stay cached
- Frequency matters more than recency
- Prevents one-time views from evicting popular content

---

### Scenario 3: Database Query Cache
**Requirements:**
- Cache expensive SQL queries
- Queries repeated frequently
- Need high hit rate

**Best Choice: LRU Cache**

**Why?**
- Recent queries likely to repeat
- Simple invalidation strategy
- Industry standard (MySQL, PostgreSQL use LRU)

---

## Advanced Topics

### Cache Invalidation Strategies
1. **TTL (Time To Live)**: Expire after fixed time
2. **Write-through**: Update cache on every write
3. **Write-back**: Update cache, async write to DB
4. **Write-around**: Write to DB, invalidate cache

### Distributed Caching
- **Redis**: In-memory data store with persistence
- **Memcached**: Simple distributed cache
- **Consistent Hashing**: Distribute keys across nodes

### Cache Stampede Problem
- Multiple requests for same missing key hit database simultaneously
- Solution: Lock/semaphore, probabilistic early expiration

---

## Interview Tips

**Common questions:**

1. **"Implement an LRU cache in O(1) time"**
   - Use HashMap + Doubly Linked List
   - HashMap for O(1) lookup
   - DLL for O(1) move to front and eviction

2. **"How do you handle cache invalidation?"**
   - TTL (time-based expiration)
   - Event-driven (invalidate on update)
   - Version-based (increment version on change)

3. **"What's the difference between LRU and LFU?"**
   - LRU: Recency matters (recent = likely to be used again)
   - LFU: Frequency matters (popular = keep it)
   - LRU better for general use, LFU for hot items

4. **"How would you implement a distributed cache?"**
   - Use Redis/Memcached
   - Consistent hashing for key distribution
   - Handle node failures (replication, failover)

**Key concepts to mention:**
- Time complexity (O(1) for get/put is critical)
- Space complexity (cache size vs hit rate tradeoff)
- Cache hit rate (measure of effectiveness)
- Eviction policy choice based on access patterns
