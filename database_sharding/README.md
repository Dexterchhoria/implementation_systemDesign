# Database Sharding Implementation (Java)

## What is Database Sharding?

Database sharding is a technique to horizontally partition data across multiple database instances (shards). Each shard contains a subset of the total data, allowing the system to scale beyond the capacity of a single database.

**Key concept:** Divide and conquer - split data across multiple databases.

**Why do we need Sharding?**
- **Scalability**: Handle more data than a single database can store
- **Performance**: Distribute load across multiple servers
- **Availability**: Failure of one shard doesn't affect others
- **Geographic distribution**: Place data closer to users
- **Cost**: Use multiple smaller databases instead of one massive one

**Real-world examples:**
- **Instagram**: Shards user data by user ID
- **Twitter**: Shards tweets by user ID
- **MongoDB**: Built-in sharding support
- **MySQL Cluster**: Horizontal partitioning
- **Cassandra**: Distributed by design with consistent hashing

---

## Sharding Strategies

### 1. Hash-Based Sharding (Modulo)

**How it works:**
```
shard_id = hash(key) % number_of_shards
```

**Example:**
```
hash("user:123") = 456789
456789 % 4 = 1  → Shard 1
```

**Pros:**
- ✓ Simple to implement
- ✓ Even distribution
- ✓ Predictable

**Cons:**
- ✗ Adding/removing shards requires massive data migration
- ✗ All data needs to be rehashed
- ✗ Not flexible

**When to use:**
- Fixed number of shards
- Uniform data distribution
- No plans to scale frequently

---

### 2. Range-Based Sharding

**How it works:**
Partition data by key ranges
```
Shard 1: A-M
Shard 2: N-Z

Shard 1: IDs 1-1000
Shard 2: IDs 1001-2000
```

**Example:**
```
user:alice → Shard 1 (A-M)
user:zoe   → Shard 2 (N-Z)
```

**Pros:**
- ✓ Good for range queries (e.g., "users A-M")
- ✓ Easy to understand
- ✓ Simple to add new ranges

**Cons:**
- ✗ Uneven distribution (hotspots)
- ✗ Some shards may be overloaded
- ✗ Requires manual rebalancing

**When to use:**
- Range queries are common
- Data has natural ranges
- Can predict distribution

---

### 3. Consistent Hashing

**How it works:**
- Map both shards and keys to a hash ring
- Each key goes to the next shard clockwise
- Uses virtual nodes for better distribution

**Example:**
```
Hash Ring (0-360°):
  Shard A: 45°, 135°, 225° (virtual nodes)
  Shard B: 90°, 180°, 270°
  
  key1 (hash=100°) → Shard A (next at 135°)
  key2 (hash=200°) → Shard A (next at 225°)
```

**Pros:**
- ✓ Minimal data migration when adding/removing shards
- ✓ Even distribution with virtual nodes
- ✓ Scalable
- ✓ Only ~1/N data moves when adding Nth shard

**Cons:**
- ✗ More complex to implement
- ✗ Requires rebalancing logic
- ✗ Range queries are difficult

**When to use:**
- Frequent scaling (adding/removing shards)
- Need minimal data migration
- Point queries (not range queries)

---

## Comparison Table

| Strategy | Distribution | Scalability | Range Queries | Complexity |
|----------|-------------|-------------|---------------|------------|
| Hash-Based | Even | Poor | No | Low |
| Range-Based | Uneven | Medium | Yes | Low |
| Consistent Hash | Even | Excellent | No | High |

---

## Key Concepts

### 1. Shard Key

**What:** The field used to determine which shard data belongs to

**Examples:**
```java
// User ID as shard key
shard = hash(user_id) % num_shards

// Geographic location
if (country == "US") → Shard 1
if (country == "EU") → Shard 2

// Time-based
if (date < 2024) → Shard 1 (archive)
if (date >= 2024) → Shard 2 (active)
```

**Choosing a good shard key:**
- ✓ High cardinality (many unique values)
- ✓ Even distribution
- ✓ Matches query patterns
- ✗ Avoid hotspots
- ✗ Avoid frequently changing values

---

### 2. Rebalancing

**What:** Moving data between shards to maintain even distribution

**Strategies:**

**a) Stop-the-world**
```
1. Stop all writes
2. Move data
3. Resume writes
```
- Simple but causes downtime

**b) Gradual Migration**
```
1. Continue serving requests
2. Copy data in background
3. Switch over when complete
```
- No downtime but complex

**c) Dual-Write**
```
1. Write to both old and new shards
2. Migrate data gradually
3. Switch reads to new shard
4. Stop dual-write
```
- Safe but requires more resources

---

### 3. Cross-Shard Queries

**Problem:** Data is split across shards

**Example:**
```sql
-- Query needs to check all shards
SELECT * FROM users WHERE age > 25
```

**Solutions:**

**a) Scatter-Gather**
```
1. Send query to all shards
2. Collect results
3. Merge and return
```
- Slow but complete

**b) Denormalization**
```
Store aggregated data separately
```
- Fast but requires maintenance

**c) Application-level joins**
```
1. Query shard 1 for user data
2. Query shard 2 for order data
3. Join in application
```
- Flexible but complex

---

## Real-World Scenarios

### Scenario 1: Social Media Platform

**Problem:**
- 1 billion users
- Single database can't handle load
- Need to scale horizontally

**Solution: Hash-based sharding by user_id**

```java
// Shard by user ID
int shard = hash(user_id) % 1000;  // 1000 shards

// User 123 always goes to same shard
shard_123 = hash(123) % 1000 = 123
```

**Benefits:**
- Even distribution
- Each shard handles ~1M users
- Queries by user_id are fast (single shard)

**Challenges:**
- Cross-user queries (e.g., "all users in NYC")
- Adding shards requires migration

---

### Scenario 2: E-commerce Platform

**Problem:**
- Products from different categories
- Some categories more popular
- Need range queries (price ranges)

**Solution: Range-based sharding by category**

```java
Shard 1: Electronics
Shard 2: Clothing
Shard 3: Books
Shard 4: Home & Garden
```

**Benefits:**
- Category queries hit single shard
- Easy to add new categories
- Can optimize per-category

**Challenges:**
- Electronics shard may be overloaded
- Need to split hot shards

---

### Scenario 3: Time-Series Data

**Problem:**
- IoT sensor data
- Billions of records per day
- Old data rarely accessed

**Solution: Time-based sharding**

```java
Shard 1: 2024-01 (archive)
Shard 2: 2024-02 (archive)
Shard 3: 2024-03 (active)
Shard 4: 2024-04 (active)
```

**Benefits:**
- Recent data on fast SSDs
- Old data on cheap storage
- Easy to drop old shards

**Challenges:**
- Cross-time queries
- Need to create new shards monthly

---

### Scenario 4: Multi-Tenant SaaS

**Problem:**
- Multiple customers (tenants)
- Each tenant's data isolated
- Some tenants much larger

**Solution: Tenant-based sharding**

```java
// Small tenants share shards
Shard 1: Tenants 1-100
Shard 2: Tenants 101-200

// Large tenants get dedicated shards
Shard 3: Tenant 201 (enterprise)
Shard 4: Tenant 202 (enterprise)
```

**Benefits:**
- Data isolation
- Can optimize per tenant
- Easy to move tenants

**Challenges:**
- Uneven distribution
- Need to monitor shard sizes

---

## Advanced Patterns

### 1. Shard Splitting

**When:** A shard becomes too large

**Process:**
```
Before:
Shard 1: Users 1-1000

After:
Shard 1a: Users 1-500
Shard 1b: Users 501-1000
```

**Steps:**
1. Create new shard
2. Copy half the data
3. Update routing
4. Delete old data

---

### 2. Shard Merging

**When:** Shards are underutilized

**Process:**
```
Before:
Shard 1: 100 records
Shard 2: 150 records

After:
Shard 1: 250 records (merged)
```

---

### 3. Hot Shard Detection

**Problem:** One shard gets too much traffic

**Solution:**
```java
// Monitor query rate per shard
if (shard.queryRate > threshold) {
    // Split shard
    // Or add read replicas
    // Or cache frequently accessed data
}
```

---

### 4. Shard Replication

**Pattern:** Each shard has replicas

```
Shard 1:
  - Primary (writes)
  - Replica 1 (reads)
  - Replica 2 (reads)

Shard 2:
  - Primary (writes)
  - Replica 1 (reads)
  - Replica 2 (reads)
```

**Benefits:**
- High availability
- Read scalability
- Disaster recovery

---

## Common Pitfalls

### 1. Wrong Shard Key

```java
// BAD: Low cardinality
shard_key = country  // Only ~200 values

// GOOD: High cardinality
shard_key = user_id  // Millions of values
```

---

### 2. Hotspots

```java
// BAD: Celebrity users cause hotspots
shard = hash(user_id) % shards
// Celebrity on Shard 3 → overloaded

// GOOD: Detect and split hot shards
if (shard.load > threshold) {
    splitShard(shard);
}
```

---

### 3. Cross-Shard Transactions

```java
// BAD: Transaction across shards
BEGIN TRANSACTION
  UPDATE shard1.users SET balance = balance - 100
  UPDATE shard2.users SET balance = balance + 100
COMMIT
// Distributed transactions are slow and complex

// GOOD: Avoid cross-shard transactions
// Use eventual consistency or saga pattern
```

---

### 4. No Rebalancing Strategy

```java
// BAD: Add shard without rebalancing
addShard(newShard);
// Old shards still overloaded

// GOOD: Rebalance after adding shard
addShard(newShard);
rebalance();
```

---

## Performance Considerations

### Single Database
```
Capacity: 1TB
QPS: 10,000
Latency: 50ms
```

### Sharded (10 shards)
```
Capacity: 10TB (10x)
QPS: 100,000 (10x)
Latency: 50ms (same)
```

**Benefits:**
- 10x capacity
- 10x throughput
- Linear scalability

**Costs:**
- More complex
- Cross-shard queries slower
- Operational overhead

---

## Project Structure

```
database_sharding/
├── src/
│   ├── Shard.java                    # Single shard
│   ├── ShardingStrategy.java         # Strategy interface
│   ├── HashBasedSharding.java        # Modulo sharding
│   ├── RangeBasedSharding.java       # Range sharding
│   ├── ConsistentHashSharding.java   # Consistent hashing
│   ├── ShardedDatabase.java          # Main database
│   └── ShardingDemo.java             # Demonstrations
└── README.md
```

---

## Usage

### Hash-Based Sharding
```java
ShardedDatabase db = new ShardedDatabase(new HashBasedSharding());

db.addShard(new Shard("shard-1", "db1.example.com", 5432));
db.addShard(new Shard("shard-2", "db2.example.com", 5432));
db.addShard(new Shard("shard-3", "db3.example.com", 5432));

db.put("user:123", "Alice");
String user = db.get("user:123");
```

### Consistent Hashing
```java
ConsistentHashSharding strategy = new ConsistentHashSharding(150);
ShardedDatabase db = new ShardedDatabase(strategy);

db.addShard(new Shard("shard-1", "db1.example.com", 5432));
db.addShard(new Shard("shard-2", "db2.example.com", 5432));

db.put("user:123", "Alice");

// Add new shard with minimal migration
Shard newShard = new Shard("shard-3", "db3.example.com", 5432);
db.addShard(newShard);
strategy.addShard(newShard);
db.rebalance();
```

---

## Running the Demo

```bash
# Compile
javac database_sharding/src/*.java

# Run
java -cp database_sharding/src ShardingDemo
```

---

## Interview Tips

**Common questions:**

1. **"What is database sharding?"**
   - Horizontal partitioning of data across multiple databases
   - Each shard contains subset of data
   - Enables scaling beyond single database capacity

2. **"What are the main sharding strategies?"**
   - Hash-based: Simple, even distribution, hard to scale
   - Range-based: Good for range queries, uneven distribution
   - Consistent hashing: Minimal migration, best for scaling

3. **"How do you choose a shard key?"**
   - High cardinality (many unique values)
   - Even distribution
   - Matches query patterns
   - Avoid hotspots

4. **"What are the challenges of sharding?"**
   - Cross-shard queries
   - Rebalancing
   - Distributed transactions
   - Operational complexity

5. **"Sharding vs Replication?"**
   - Sharding: Horizontal scaling (more capacity)
   - Replication: Vertical scaling (more availability/reads)
   - Use both: Shard for capacity, replicate for availability

6. **"How do you handle shard failures?"**
   - Replication (primary + replicas)
   - Automatic failover
   - Route to healthy shards
   - Backup and restore

**Key concepts to mention:**
- Horizontal partitioning
- Shard key selection
- Three main strategies (hash, range, consistent)
- Rebalancing challenges
- Cross-shard queries
- Real-world examples (Instagram, Twitter)
- Trade-offs (complexity vs scalability)
