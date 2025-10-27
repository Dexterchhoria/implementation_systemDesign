# Distributed Lock Implementation (Java)

## What is a Distributed Lock?

A distributed lock is a synchronization mechanism that coordinates access to shared resources across multiple processes or machines. Think of it as a bathroom lock - only one person can use it at a time, even if multiple people want to.

**Key difference from regular locks:**
- Regular lock: Works within single process (JVM)
- Distributed lock: Works across multiple processes/servers

**Why do we need distributed locks?**
- **Prevent race conditions**: Multiple servers updating same data
- **Ensure consistency**: Only one process modifies resource at a time
- **Coordinate tasks**: Prevent duplicate job execution
- **Resource management**: Limit concurrent access
- **Leader election**: Choose one server as coordinator

**Real-world examples:**
- **Cron jobs**: Ensure job runs on only one server
- **Inventory updates**: Prevent overselling (two users buying last item)
- **File processing**: Prevent duplicate processing
- **Database migrations**: Run migration on one server only
- **Cache invalidation**: Coordinate cache updates

---

## Core Challenges

### 1. Mutual Exclusion
**Problem:** Only one process should hold lock at a time

**Solution:** Atomic operations (SET NX in Redis, compare-and-swap)

### 2. Deadlock Prevention
**Problem:** Process crashes while holding lock, others wait forever

**Solution:** Automatic expiration (TTL - Time To Live)

**Example:**
```
Process A acquires lock with 10s TTL
Process A crashes after 5s
Lock auto-expires after 10s
Process B can now acquire lock
```

### 3. Lock Ownership
**Problem:** Process A releases Process B's lock by mistake

**Solution:** Token-based ownership (UUID)

**Example:**
```
Process A: acquire(key) → token="abc123"
Process B: acquire(key) → fails (already locked)
Process A: release(key, token="abc123") → success
Process B: release(key, token="xyz789") → fails (not owner)
```

### 4. Clock Skew
**Problem:** Different servers have different times

**Solution:** 
- Use monotonic clocks
- Redlock algorithm (majority consensus)
- Fencing tokens

---

## Implementation Approaches

### 1. Database-Based Lock

**How it works:**
```sql
-- Acquire lock
INSERT INTO locks (resource_id, owner, expires_at)
VALUES ('resource1', 'server1', NOW() + INTERVAL 10 SECOND)
ON DUPLICATE KEY UPDATE owner='server1';

-- Release lock
DELETE FROM locks WHERE resource_id='resource1' AND owner='server1';
```

**Pros:**
- Simple to implement
- Uses existing infrastructure
- ACID guarantees

**Cons:**
- Slow (disk I/O)
- Database becomes bottleneck
- Not suitable for high-frequency locks

**When to use:** Low-frequency locks, existing DB infrastructure

---

### 2. Redis-Based Lock (Most Common)

**How it works:**
```
-- Acquire lock (atomic)
SET lock:resource1 "token123" NX PX 10000

-- Release lock (Lua script for atomicity)
if redis.call("get", KEYS[1]) == ARGV[1] then
    return redis.call("del", KEYS[1])
else
    return 0
end
```

**Pros:**
- Fast (in-memory)
- Atomic operations
- Built-in TTL
- Simple

**Cons:**
- Single point of failure (without replication)
- Clock skew issues
- Not 100% safe in all scenarios

**When to use:** Most production systems (99% of cases)

---

### 3. Redlock Algorithm (Redis Distributed)

**How it works:**
1. Get current time
2. Try to acquire lock on N/2 + 1 Redis instances
3. If majority acquired within timeout, lock successful
4. Otherwise, release all locks

**Example with 5 Redis instances:**
```
Try to acquire on: Redis1, Redis2, Redis3, Redis4, Redis5
Success on: Redis1, Redis3, Redis4 (3 out of 5)
Result: Lock acquired (majority)
```

**Pros:**
- More reliable than single Redis
- Handles Redis failures
- No single point of failure

**Cons:**
- Complex implementation
- Higher latency
- More resources needed

**When to use:** Critical operations, high availability requirements

---

### 4. ZooKeeper-Based Lock

**How it works:**
1. Create ephemeral sequential node
2. Check if it's the smallest node
3. If yes, lock acquired
4. If no, watch previous node

**Example:**
```
/locks/resource1/lock-0000000001 (Process A)
/locks/resource1/lock-0000000002 (Process B)
/locks/resource1/lock-0000000003 (Process C)

Process A has lock (smallest number)
Process B waits for A
Process C waits for B
```

**Pros:**
- Strong consistency
- Automatic cleanup (ephemeral nodes)
- Fair ordering (FIFO)

**Cons:**
- Complex setup
- Higher latency
- Requires ZooKeeper cluster

**When to use:** Strong consistency requirements, leader election

---

### 5. Etcd-Based Lock

**How it works:**
- Similar to ZooKeeper
- Uses lease mechanism
- Automatic expiration

**Pros:**
- Strong consistency (Raft consensus)
- Simple API
- Built-in TTL

**Cons:**
- Requires etcd cluster
- Higher latency than Redis

**When to use:** Kubernetes environments, strong consistency needs

---

## Comparison Table

| Approach | Speed | Reliability | Complexity | Use Case |
|----------|-------|-------------|------------|----------|
| Database | Slow | Medium | Low | Low-frequency locks |
| Redis (single) | Fast | Medium | Low | **Most common** |
| Redlock | Medium | High | Medium | Critical operations |
| ZooKeeper | Medium | Very High | High | Leader election |
| Etcd | Medium | Very High | Medium | Kubernetes, distributed systems |

---

## Common Patterns

### 1. Lock with Retry

**Problem:** Lock acquisition fails, what to do?

**Solution:** Retry with exponential backoff

```java
int retries = 0;
int maxRetries = 5;
long backoff = 100; // ms

while (retries < maxRetries) {
    if (lock.acquire(key, timeout)) {
        try {
            // Critical section
        } finally {
            lock.release(key);
        }
        return;
    }
    
    Thread.sleep(backoff);
    backoff *= 2; // Exponential backoff
    retries++;
}

throw new Exception("Failed to acquire lock");
```

---

### 2. Lock with Auto-Renewal

**Problem:** Task takes longer than TTL, lock expires

**Solution:** Background thread renews lock periodically

```java
lock.acquire(key, 10000); // 10s TTL

// Start renewal thread
ScheduledExecutorService scheduler = ...;
scheduler.scheduleAtFixedRate(() -> {
    lock.renew(key); // Extend TTL
}, 5, 5, TimeUnit.SECONDS); // Renew every 5s

try {
    // Long-running task
} finally {
    scheduler.shutdown();
    lock.release(key);
}
```

---

### 3. Try-Lock Pattern

**Problem:** Don't want to wait for lock

**Solution:** Try once, fail fast

```java
if (lock.tryAcquire(key)) {
    try {
        // Critical section
    } finally {
        lock.release(key);
    }
} else {
    // Lock not available, do something else
    log.warn("Resource busy, skipping task");
}
```

---

### 4. Reentrant Lock

**Problem:** Same process needs to acquire lock multiple times

**Solution:** Track lock count per owner

```java
class ReentrantDistributedLock {
    Map<String, Integer> lockCounts = new HashMap<>();
    
    boolean acquire(String key) {
        String owner = getCurrentProcess();
        if (isOwner(key, owner)) {
            lockCounts.put(key, lockCounts.get(key) + 1);
            return true;
        }
        // Normal acquire logic
    }
    
    boolean release(String key) {
        int count = lockCounts.get(key);
        if (count > 1) {
            lockCounts.put(key, count - 1);
            return true;
        }
        // Normal release logic
    }
}
```

---

## Real-World Scenarios

### Scenario 1: Cron Job Coordination
**Problem:**
- 10 servers run same cron job
- Job should execute only once
- Job runs every hour

**Solution: Distributed Lock**

```java
@Scheduled(cron = "0 0 * * * *") // Every hour
public void processOrders() {
    String lockKey = "cron:process-orders";
    
    if (lock.acquire(lockKey, 60000)) { // 1 minute timeout
        try {
            // Process orders
            log.info("Processing orders on server: " + serverId);
        } finally {
            lock.release(lockKey);
        }
    } else {
        log.info("Another server is processing orders");
    }
}
```

**Why distributed lock?**
- Prevents duplicate processing
- Only one server executes
- Automatic failover if server crashes (TTL)

---

### Scenario 2: Inventory Management
**Problem:**
- Last item in stock
- Two users try to buy simultaneously
- Must prevent overselling

**Solution: Distributed Lock per Product**

```java
public boolean purchaseProduct(String productId, String userId) {
    String lockKey = "product:" + productId;
    
    if (lock.acquire(lockKey, 5000)) { // 5s timeout
        try {
            // Check inventory
            int stock = getStock(productId);
            if (stock > 0) {
                // Deduct inventory
                updateStock(productId, stock - 1);
                // Create order
                createOrder(userId, productId);
                return true;
            }
            return false; // Out of stock
        } finally {
            lock.release(lockKey);
        }
    }
    
    throw new Exception("Failed to acquire lock");
}
```

**Why distributed lock?**
- Prevents race condition
- Ensures atomic inventory check + update
- Works across multiple servers

---

### Scenario 3: File Processing
**Problem:**
- 1000 files to process
- 5 worker servers
- Each file processed exactly once

**Solution: Lock per File**

```java
public void processFiles() {
    List<String> files = getUnprocessedFiles();
    
    for (String file : files) {
        String lockKey = "file:" + file;
        
        if (lock.tryAcquire(lockKey)) {
            try {
                processFile(file);
                markAsProcessed(file);
            } finally {
                lock.release(lockKey);
            }
        }
        // If lock fails, another worker is processing this file
    }
}
```

**Why distributed lock?**
- Prevents duplicate processing
- Load balancing (workers pick available files)
- Fault tolerance (if worker crashes, lock expires)

---

### Scenario 4: Leader Election
**Problem:**
- 3 servers in cluster
- Need one leader for coordination
- Leader can fail, need automatic re-election

**Solution: Leader Lock**

```java
public void electLeader() {
    String lockKey = "cluster:leader";
    
    while (true) {
        if (lock.acquire(lockKey, 30000)) { // 30s TTL
            try {
                log.info("I am the leader!");
                
                // Leader responsibilities
                while (isLeader()) {
                    coordinateTasks();
                    lock.renew(lockKey); // Keep leadership
                    Thread.sleep(10000);
                }
            } finally {
                lock.release(lockKey);
            }
        } else {
            log.info("I am a follower");
            Thread.sleep(5000); // Wait and retry
        }
    }
}
```

**Why distributed lock?**
- Automatic leader election
- Failover (if leader crashes, lock expires)
- Simple implementation

---

## Advanced Topics

### 1. Fencing Tokens

**Problem:** Lock expires, but process doesn't know

**Solution:** Monotonically increasing token

```
Process A: acquire() → token=1
Process A: slow operation...
Lock expires (TTL)
Process B: acquire() → token=2
Process A: tries to write with token=1
Database: Rejects (token < 2)
```

### 2. Redlock Algorithm Details

**Steps:**
1. Get current time (T1)
2. Try to acquire lock on N instances
3. Calculate time taken (T2 - T1)
4. If acquired on majority AND time < TTL, success
5. Otherwise, release all locks

**Why majority?**
- Handles network partitions
- Prevents split-brain

### 3. Lock Granularity

**Coarse-grained:**
```java
lock.acquire("database"); // Locks entire database
```

**Fine-grained:**
```java
lock.acquire("user:123"); // Locks specific user
```

**Trade-off:**
- Coarse: Simple, low contention, but less parallelism
- Fine: High parallelism, but more locks to manage

---

## Common Pitfalls

### 1. Forgetting to Release Lock
```java
// BAD
lock.acquire(key);
doWork(); // If this throws exception, lock never released

// GOOD
lock.acquire(key);
try {
    doWork();
} finally {
    lock.release(key); // Always release
}
```

### 2. TTL Too Short
```java
// BAD
lock.acquire(key, 1000); // 1s TTL
processLargeFile(); // Takes 10s, lock expires!

// GOOD
lock.acquire(key, 60000); // 60s TTL
// Or use auto-renewal
```

### 3. Not Checking Lock Ownership
```java
// BAD
lock.release(key); // Releases anyone's lock

// GOOD
lock.release(key, token); // Only owner can release
```

---

## Project Structure

```
distributed_lock/
├── src/
│   ├── DistributedLock.java (interface)
│   ├── SimpleLock.java (in-memory)
│   ├── RedisLock.java (simulated)
│   ├── DatabaseLock.java
│   └── DistributedLockDemo.java
└── README.md
```

---

## Usage

```java
// Redis-based lock
DistributedLock lock = new RedisLock();

String key = "resource:123";
if (lock.acquire(key, 10000)) { // 10s timeout
    try {
        // Critical section
        updateResource();
    } finally {
        lock.release(key);
    }
}
```

---

## Interview Tips

**Common questions:**

1. **"How do you implement a distributed lock?"**
   - Redis: SET NX with TTL
   - Token-based ownership
   - Automatic expiration
   - Lua script for atomic release

2. **"What if the process crashes while holding the lock?"**
   - TTL (Time To Live) auto-expires lock
   - Other processes can acquire after expiration
   - Trade-off: TTL too short = lock expires during work

3. **"How do you prevent one process from releasing another's lock?"**
   - Token-based ownership (UUID)
   - Store token when acquiring
   - Check token when releasing

4. **"What's the difference between Redis lock and Redlock?"**
   - Redis: Single instance, fast but less reliable
   - Redlock: Multiple instances, majority consensus, more reliable

5. **"How do you handle lock expiration during long operations?"**
   - Auto-renewal (background thread extends TTL)
   - Fencing tokens (detect stale operations)
   - Increase TTL (if operation time is predictable)

6. **"What are alternatives to distributed locks?"**
   - Optimistic locking (version numbers)
   - Database transactions (ACID)
   - Message queues (serialize operations)
   - Consensus algorithms (Raft, Paxos)

**Key concepts to mention:**
- Mutual exclusion
- Deadlock prevention (TTL)
- Lock ownership (tokens)
- Atomic operations (SET NX)
- Trade-offs (speed vs reliability)
- Real-world examples (Redis, ZooKeeper)
