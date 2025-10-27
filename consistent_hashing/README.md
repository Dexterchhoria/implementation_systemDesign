# Consistent Hashing Implementation (Java)

## What is Consistent Hashing?

Consistent hashing is a distributed hashing technique that minimizes key redistribution when nodes are added or removed. Think of it as a smart way to distribute data across servers where adding/removing a server doesn't require moving all the data.

**Traditional hashing problem:**
```
Server = hash(key) % N

Problem: When N changes (add/remove server), 
ALL keys need to be remapped!

Example:
3 servers: key "user123" → hash % 3 = Server 2
4 servers: key "user123" → hash % 4 = Server 0 (moved!)
```

**Consistent hashing solution:**
```
Only K/N keys need to be remapped (K = total keys, N = servers)
Instead of ALL keys being remapped
```

**Why do we need consistent hashing?**
- **Minimal disruption**: Adding/removing servers doesn't break everything
- **Scalability**: Easy to scale up/down
- **Load balancing**: Distribute data evenly
- **Fault tolerance**: Handle server failures gracefully
- **Cache efficiency**: Minimize cache misses during scaling

**Real-world examples:**
- **Amazon DynamoDB**: Partition data across nodes
- **Cassandra**: Distribute data in cluster
- **Memcached**: Distribute cache keys across servers
- **CDN**: Route users to nearest server
- **Load balancers**: Distribute requests with session affinity

---

## The Problem with Traditional Hashing

### Example: Cache Servers

**Setup:**
- 3 cache servers
- 1000 keys to distribute
- Traditional hash: `server = hash(key) % 3`

**Distribution:**
```
Server 0: ~333 keys
Server 1: ~333 keys
Server 2: ~333 keys
```

**Problem: Add 4th server**
```
New hash: server = hash(key) % 4

Result: ~750 keys remapped (75%!)
- Server 0: Different keys
- Server 1: Different keys
- Server 2: Different keys
- Server 3: New keys

Cache hit rate drops to ~25%
```

**Impact:**
- 75% cache misses
- Database overload
- Slow response times
- Potential outage

---

## How Consistent Hashing Works

### 1. Hash Ring Concept

**Imagine a circle (0 to 2^32-1):**
```
         0
    ┌────────┐
    │        │
2^32│  RING  │
    │        │
    └────────┘
```

**Place servers on the ring:**
```
         0
    ┌────S1───┐
    │         │
   S3   RING  S2
    │         │
    └─────────┘
```

**Place keys on the ring:**
```
         0
    ┌────S1───┐
    │  k1  k2 │
   S3   RING  S2
    │ k3      │
    └─────────┘
```

**Rule: Key goes to next server clockwise**
```
k1 → S1 (next clockwise)
k2 → S2 (next clockwise)
k3 → S3 (next clockwise)
```

---

### 2. Adding a Server

**Before (3 servers):**
```
         0
    ┌────S1───┐
    │  k1  k2 │
   S3   RING  S2
    │ k3      │
    └─────────┘

k1 → S1
k2 → S2
k3 → S3
```

**After adding S4:**
```
         0
    ┌────S1───┐
    │  k1  k2 │
   S3   RING  S2
    │ k3  S4  │
    └─────────┘

k1 → S1 (unchanged)
k2 → S2 (unchanged)
k3 → S4 (moved from S3)

Only 1 key moved (33% instead of 75%)!
```

---

### 3. Virtual Nodes (Replicas)

**Problem with basic ring:**
- Uneven distribution
- Hotspots (one server gets too much)

**Solution: Virtual nodes**
```
Each physical server → Multiple virtual nodes on ring

Server 1 → S1-1, S1-2, S1-3
Server 2 → S2-1, S2-2, S2-3
Server 3 → S3-1, S3-2, S3-3
```

**Ring with virtual nodes:**
```
         0
    ┌─S1-1─S2-1─┐
    │           │
S3-1│    RING   │S1-2
    │           │
S2-2│           │S3-2
    └─S1-3─S2-3─┘
```

**Benefits:**
- More even distribution
- Better load balancing
- Smoother scaling

**Typical values:**
- 100-200 virtual nodes per physical server
- Trade-off: More virtual nodes = better distribution but more memory

---

## Mathematical Analysis

### Traditional Hashing
```
N servers, K keys

Add 1 server:
Keys remapped = K × (N / (N+1))

Example: 3 servers, 1000 keys
Keys remapped = 1000 × (3/4) = 750 keys (75%)
```

### Consistent Hashing
```
N servers, K keys

Add 1 server:
Keys remapped = K / (N+1)

Example: 3 servers, 1000 keys
Keys remapped = 1000 / 4 = 250 keys (25%)
```

### With Virtual Nodes
```
V virtual nodes per server

Standard deviation of load:
σ = O(1/√V)

More virtual nodes → More even distribution
```

---

## Implementation Details

### 1. Data Structure

**TreeMap (Red-Black Tree):**
```java
TreeMap<Long, Server> ring;

Operations:
- Add node: O(log N)
- Remove node: O(log N)
- Find node: O(log N)
```

**Why TreeMap?**
- Sorted keys (hash values)
- Efficient ceiling/floor operations
- O(log N) lookup

### 2. Hash Function

**Requirements:**
- Uniform distribution
- Deterministic (same input → same output)
- Fast

**Common choices:**
- MD5 (128-bit)
- SHA-1 (160-bit)
- MurmurHash (fast, good distribution)

### 3. Virtual Nodes

**Implementation:**
```java
for (int i = 0; i < virtualNodes; i++) {
    long hash = hash(server + "#" + i);
    ring.put(hash, server);
}
```

**Key insight:**
- "Server1#0", "Server1#1", "Server1#2" → Different hashes
- Spreads server across ring

---

## Real-World Scenarios

### Scenario 1: Distributed Cache (Memcached)

**Problem:**
- 10 cache servers
- 1 million keys
- Need to add 2 more servers

**Traditional hashing:**
```
Before: server = hash(key) % 10
After:  server = hash(key) % 12

Result: ~833,333 keys remapped (83%)
Cache hit rate drops to 17%
Database overload
```

**Consistent hashing:**
```
Before: 10 servers on ring
After:  12 servers on ring

Result: ~166,667 keys remapped (17%)
Cache hit rate stays at 83%
Smooth scaling
```

**Why consistent hashing?**
- Minimal cache invalidation
- Gradual load redistribution
- No database spike

---

### Scenario 2: CDN (Content Delivery Network)

**Problem:**
- Route users to nearest server
- Servers go down/up frequently
- Need session affinity (same user → same server)

**Solution: Consistent hashing with IP-based routing**

```java
String userIP = "192.168.1.100";
Server server = consistentHash.getNode(userIP);

// Same user always routes to same server
// Unless that server is removed
```

**Benefits:**
- Session persistence
- Minimal disruption when server fails
- Geographic load balancing

---

### Scenario 3: Database Sharding

**Problem:**
- 1 billion users
- Need to partition across 100 database shards
- Will add more shards as users grow

**Traditional sharding:**
```
shard = hash(userId) % 100

Problem: Adding shard 101 requires resharding ALL data
```

**Consistent hashing:**
```
shard = consistentHash.getNode(userId)

Adding shard 101: Only 1% of data moves
```

**Migration strategy:**
```
1. Add new shard to ring
2. Identify keys that moved
3. Migrate only those keys
4. Update routing
```

---

### Scenario 4: Load Balancer with Session Affinity

**Problem:**
- 5 application servers
- Users have sessions (shopping cart, login state)
- Need same user → same server

**Solution: IP hash with consistent hashing**

```java
String clientIP = request.getRemoteAddr();
Server server = consistentHash.getNode(clientIP);
proxy.forward(request, server);
```

**Benefits:**
- Session persistence (no shared session store needed)
- When server fails, only its users affected
- Other users unaffected

---

## Comparison with Alternatives

### 1. Consistent Hashing vs Range Partitioning

**Range partitioning:**
```
Users A-M → Server 1
Users N-Z → Server 2

Pros: Simple, range queries easy
Cons: Uneven distribution (more users start with A)
```

**Consistent hashing:**
```
Users distributed by hash

Pros: Even distribution
Cons: Range queries difficult
```

### 2. Consistent Hashing vs Rendezvous Hashing

**Rendezvous (Highest Random Weight):**
```
For each key:
  For each server:
    score = hash(key + server)
  Choose server with highest score

Pros: No ring structure, simpler
Cons: O(N) lookup (slower)
```

**Consistent hashing:**
```
Pros: O(log N) lookup (faster)
Cons: More complex (ring structure)
```

---

## Advanced Topics

### 1. Weighted Consistent Hashing

**Problem:** Servers have different capacities

**Solution:** More virtual nodes for powerful servers

```java
Server1 (8 cores): 200 virtual nodes
Server2 (4 cores): 100 virtual nodes
Server3 (2 cores): 50 virtual nodes

Result: Server1 gets ~57% of load
        Server2 gets ~29% of load
        Server3 gets ~14% of load
```

### 2. Bounded Loads

**Problem:** One server gets too much load

**Solution:** Limit max load per server

```java
maxLoad = avgLoad × 1.25 // 25% above average

if (server.load > maxLoad) {
    // Route to next server
}
```

### 3. Replication

**Problem:** Data loss if server fails

**Solution:** Store data on N consecutive servers

```java
// Store on 3 servers
Server primary = getNode(key);
Server replica1 = getNextNode(primary);
Server replica2 = getNextNode(replica1);

// Write to all 3
```

---

## Common Pitfalls

### 1. Too Few Virtual Nodes
```java
// BAD
ConsistentHash hash = new ConsistentHash(10); // Only 10 virtual nodes

Result: Uneven distribution, hotspots
```

```java
// GOOD
ConsistentHash hash = new ConsistentHash(150); // 150 virtual nodes

Result: Even distribution
```

### 2. Poor Hash Function
```java
// BAD
int hash(String key) {
    return key.hashCode(); // Java's hashCode is not uniform
}
```

```java
// GOOD
long hash(String key) {
    return MD5(key); // Cryptographic hash, uniform distribution
}
```

### 3. Not Handling Server Failures
```java
// BAD
Server server = getNode(key);
return server.get(key); // What if server is down?
```

```java
// GOOD
Server server = getNode(key);
if (!server.isHealthy()) {
    server = getNextNode(server); // Failover
}
return server.get(key);
```

---

## Performance Characteristics

| Operation | Time Complexity | Space Complexity |
|-----------|----------------|------------------|
| Add node | O(V log N) | O(VN) |
| Remove node | O(V log N) | O(VN) |
| Get node | O(log N) | O(VN) |
| Rebalance | O(K/N) keys | - |

Where:
- N = number of physical nodes
- V = virtual nodes per physical node
- K = total number of keys

---

## Project Structure

```
consistent_hashing/
├── src/
│   ├── ConsistentHash.java
│   ├── Server.java
│   └── ConsistentHashDemo.java
└── README.md
```

---

## Usage

```java
// Create consistent hash with 150 virtual nodes
ConsistentHash<String> hash = new ConsistentHash<>(150);

// Add servers
hash.addNode("Server1");
hash.addNode("Server2");
hash.addNode("Server3");

// Get server for key
String server = hash.getNode("user:12345");
System.out.println("Key goes to: " + server);

// Add new server (minimal redistribution)
hash.addNode("Server4");
```

---

## Interview Tips

**Common questions:**

1. **"What problem does consistent hashing solve?"**
   - Minimizes key redistribution when nodes added/removed
   - Traditional hash: 75%+ keys move
   - Consistent hash: Only K/N keys move

2. **"How does consistent hashing work?"**
   - Hash ring (0 to 2^32-1)
   - Place servers and keys on ring
   - Key goes to next server clockwise
   - Adding server only affects adjacent keys

3. **"What are virtual nodes and why use them?"**
   - Multiple positions per physical server
   - Better load distribution
   - Prevents hotspots
   - Typical: 100-200 virtual nodes per server

4. **"What's the time complexity?"**
   - Add/Remove: O(V log N)
   - Lookup: O(log N)
   - Uses TreeMap (Red-Black Tree)

5. **"How do you handle uneven server capacities?"**
   - Weighted consistent hashing
   - More virtual nodes for powerful servers
   - Example: 8-core server gets 2x virtual nodes of 4-core

6. **"What are alternatives to consistent hashing?"**
   - Rendezvous hashing (simpler, slower O(N))
   - Range partitioning (simple, uneven)
   - Jump hash (Google's algorithm, no ring)

**Key concepts to mention:**
- Hash ring visualization
- Virtual nodes for even distribution
- O(log N) lookup with TreeMap
- Minimal key redistribution (K/N)
- Real-world examples (DynamoDB, Cassandra, Memcached)
- Trade-offs (complexity vs performance)
