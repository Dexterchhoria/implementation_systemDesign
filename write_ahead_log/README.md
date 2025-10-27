# Write-Ahead Log (WAL) Implementation (Java)

## What is Write-Ahead Log (WAL)?

Write-Ahead Log (WAL) is a technique where changes are written to a log file BEFORE being applied to the actual data. This ensures durability and enables crash recovery.

**Key principle:** Log first, modify data later.

**Traditional approach (unsafe):**

```
1. Modify data in memory
2. Write to disk
3. 💥 Crash before write completes
4. ✗ Data lost!
```

**WAL approach (safe):**

```
1. Write change to WAL (synced to disk)
2. Modify data in memory
3. 💥 Crash before data write
4. ✓ Replay WAL to recover!
```

**Why use WAL?**

- **Durability**: Survives crashes and power failures
- **Crash recovery**: Replay log to restore state
- **ACID compliance**: Guarantees Durability in ACID
- **Performance**: Sequential writes are faster than random writes
- **Atomicity**: Group operations in transactions

**Real-world examples:**

- **PostgreSQL**: pg_wal directory (formerly pg_xlog)
- **MySQL InnoDB**: ib_logfile0, ib_logfile1
- **SQLite**: WAL mode (-wal file)
- **Redis**: AOF (Append-Only File)
- **Kafka**: Commit log
- **Cassandra**: Commit log

---

## Core Concepts

### 1. Log Entry

**What:** Record of a single operation

**Structure:**

```java
LogEntry {
    sequenceNumber: 1
    operation: "PUT"
    key: "user:123"
    value: "Alice"
    timestamp: 2024-01-15T10:30:00Z
    checksum: 0x1234ABCD
}
```

**Properties:**

- Sequential numbering
- Immutable
- Checksummed (detect corruption)
- Timestamped

---

### 2. Write-Ahead Protocol

**Order of operations:**

```
1. Create log entry
2. Write to WAL file
3. Sync to disk (fsync)
4. Modify in-memory data
5. Return success
```

**Example:**

```java
// Step 1-3: Write to WAL
LogEntry entry = wal.append("PUT", "key1", "value1");

// Step 4: Modify data
data.put("key1", "value1");

// Step 5: Success!
```

**Critical:** WAL must be synced BEFORE data modification!

---

### 3. Crash Recovery

**Process:**

```
1. Database crashes
2. Restart database
3. Read WAL from disk
4. Replay all log entries
5. Restore state
```

**Example:**

```java
// After crash
List<LogEntry> entries = wal.readAllEntries();

for (LogEntry entry : entries) {
    switch (entry.operation) {
        case "PUT":
            data.put(entry.key, entry.value);
            break;
        case "DELETE":
            data.remove(entry.key);
            break;
    }
}
```

**Result:** All committed operations recovered!

---

### 4. Checkpointing

**Problem:** WAL grows indefinitely

**Solution:** Periodic checkpoints

**Process:**

```
1. Persist in-memory data to disk
2. Truncate WAL (remove old entries)
3. Keep only recent uncommitted entries
```

**Example:**

```java
// Checkpoint every 100 operations
if (operationCount % 100 == 0) {
    persistDataToDisk();
    wal.truncate(currentSequenceNumber);
}
```

**Benefits:**

- Prevents unbounded growth
- Faster recovery (fewer entries to replay)
- Balances durability and performance

---

## WAL vs Other Approaches

### 1. WAL vs Shadow Paging

**Shadow Paging:**

```
1. Copy page
2. Modify copy
3. Atomically switch pointer
```

**Pros:**

- No log needed
- Simple recovery

**Cons:**

- Random I/O (slow)
- Fragmentation
- Complex page management

**WAL:**

```
1. Write to log (sequential I/O)
2. Modify in place
```

**Pros:**

- Fast sequential writes
- Better performance
- Industry standard

**Cons:**

- Need recovery process
- Log management

---

### 2. WAL vs Journaling

**Journaling (filesystem):**

```
1. Write metadata to journal
2. Write data to disk
3. Commit journal
```

**WAL (database):**

```
1. Write operation to log
2. Apply to data
3. Checkpoint
```

**Similarity:** Both log-based
**Difference:** Journaling for metadata, WAL for all data

---

## Durability Guarantees

### 1. fsync (Force Sync)

**What:** Flush data from OS cache to disk

**Without fsync:**

```
write(data) → OS cache → ??? (might not be on disk)
💥 Power failure → Data lost!
```

**With fsync:**

```
write(data) → OS cache → fsync() → Disk
💥 Power failure → Data safe!
```

**Code:**

```java
logFile.write(data);
logFile.getFD().sync(); // Force to disk
```

**Cost:** Slower (disk I/O) but durable

---

### 2. Write Modes

**Mode 1: Synchronous (rwd)**

```java
RandomAccessFile file = new RandomAccessFile(path, "rwd");
// Every write synced to disk
```

**Mode 2: Asynchronous (rw)**

```java
RandomAccessFile file = new RandomAccessFile(path, "rw");
// Writes buffered, manual sync needed
```

**Trade-off:**

- Synchronous: Slower but durable
- Asynchronous: Faster but risky

---

### 3. Group Commit

**Problem:** Syncing every write is slow

**Solution:** Batch multiple writes

**Example:**

```java
// Collect writes
List<LogEntry> batch = new ArrayList<>();
batch.add(entry1);
batch.add(entry2);
batch.add(entry3);

// Write all at once
for (LogEntry entry : batch) {
    wal.write(entry);
}

// Single sync
wal.sync();
```

**Benefit:** Amortize sync cost across multiple operations

---

## Real-World Scenarios

### Scenario 1: Database Transaction

**Requirements:**

- Atomic commit
- Durable writes
- Crash recovery

**WAL Solution:**

```java
// Transaction
BEGIN TRANSACTION
  UPDATE accounts SET balance = balance - 100 WHERE id = 1
  UPDATE accounts SET balance = balance + 100 WHERE id = 2
COMMIT

// WAL entries
1. BEGIN_TXN(txn_id=123)
2. UPDATE(account=1, balance=900)
3. UPDATE(account=2, balance=1100)
4. COMMIT_TXN(txn_id=123)

// If crash before COMMIT:
// → Rollback (ignore incomplete transaction)

// If crash after COMMIT:
// → Replay WAL to recover
```

---

### Scenario 2: Redis Persistence

**Problem:**

- In-memory database
- Need durability
- Fast writes

**WAL Solution (AOF):**

```
# Append-Only File
SET user:1 "Alice"
SET user:2 "Bob"
INCR counter
DEL temp:key
```

**Recovery:**

```
1. Read AOF
2. Replay commands
3. Restore state
```

**Optimization:**

```
# AOF rewrite (compaction)
SET user:1 "Alice"
SET user:2 "Bob"
SET counter "42"
# (removed DEL temp:key)
```

---

### Scenario 3: Kafka Commit Log

**Architecture:**

```
Producer → Kafka → WAL (commit log) → Disk
                 ↓
              Consumers
```

**Properties:**

- Append-only log
- Sequential writes (fast)
- Durable (replicated)
- Replay from any offset

**Benefits:**

- High throughput
- Fault tolerance
- Time travel (replay)

---

### Scenario 4: PostgreSQL WAL

**Structure:**

```
pg_wal/
├── 000000010000000000000001
├── 000000010000000000000002
├── 000000010000000000000003
└── ...
```

**Operations:**

```
1. INSERT → WAL entry
2. UPDATE → WAL entry
3. DELETE → WAL entry
4. COMMIT → WAL entry
```

**Recovery:**

```
1. Crash occurs
2. Postgres restarts
3. Reads WAL files
4. Replays operations
5. Database consistent
```

**Replication:**

```
Primary → WAL → Standby
         (stream)
```

---

## Advanced Patterns

### 1. Logical vs Physical Logging

**Physical Logging:**

```
LogEntry {
    page: 42
    offset: 100
    oldData: [0x01, 0x02, 0x03]
    newData: [0x04, 0x05, 0x06]
}
```

**Pros:**

- Exact byte-level changes
- Fast recovery

**Cons:**

- Large log size
- Tied to storage format

**Logical Logging:**

```
LogEntry {
    operation: "UPDATE"
    table: "users"
    key: 123
    value: "Alice"
}
```

**Pros:**

- Smaller log size
- Storage-independent
- Can replay on different format

**Cons:**

- Slower recovery
- Need to recompute

---

### 2. REDO vs UNDO Logging

**REDO Log:**

```
Record: "Set balance to 1000"
Recovery: Apply change again
```

**UNDO Log:**

```
Record: "Balance was 900"
Recovery: Revert to old value
```

**REDO + UNDO (ARIES):**

```
1. UNDO uncommitted transactions
2. REDO committed transactions
```

---

### 3. Log Structured Merge (LSM) Tree

**Concept:** Everything is a log

**Structure:**

```
MemTable (in-memory)
    ↓ (flush)
SSTable (on-disk, immutable)
    ↓ (compact)
Merged SSTable
```

**Used in:**

- Cassandra
- RocksDB
- LevelDB
- HBase

**Benefits:**

- Fast writes (append-only)
- Good for write-heavy workloads

---

### 4. Multi-Version Concurrency Control (MVCC)

**Combine WAL with MVCC:**

```
Transaction 1: Read version 5
Transaction 2: Write version 6 (to WAL)
Transaction 1: Still sees version 5
```

**Benefits:**

- Readers don't block writers
- Writers don't block readers
- Snapshot isolation

---

## Common Pitfalls

### 1. Not Syncing to Disk

```java
// BAD: Data might be lost
logFile.write(data);
// No sync!

// GOOD: Force to disk
logFile.write(data);
logFile.getFD().sync();
```

---

### 2. Modifying Data Before WAL

```java
// BAD: Wrong order!
data.put(key, value);  // Modify first
wal.append(entry);     // Log second
// If crash between → data lost!

// GOOD: WAL first
wal.append(entry);     // Log first
data.put(key, value);  // Modify second
```

---

### 3. No Checkpointing

```java
// BAD: WAL grows forever
for (int i = 0; i < 1000000; i++) {
    wal.append(entry);
}
// Recovery takes forever!

// GOOD: Periodic checkpoints
if (i % 1000 == 0) {
    checkpoint();
}
```

---

### 4. Ignoring Corruption

```java
// BAD: No validation
LogEntry entry = readFromDisk();
apply(entry);  // Might be corrupted!

// GOOD: Validate checksum
LogEntry entry = readFromDisk();
if (entry.isValid()) {
    apply(entry);
} else {
    handleCorruption();
}
```

---

## Performance Considerations

### Write Performance

**Without WAL:**

```
Random writes to data file
→ Slow (seek time)
→ 100-200 IOPS (HDD)
```

**With WAL:**

```
Sequential writes to log
→ Fast (no seeks)
→ 10,000+ IOPS (HDD)
→ 100,000+ IOPS (SSD)
```

**Improvement:** 50-100x faster!

---

### Recovery Performance

**Without checkpoint:**

```
Replay 1,000,000 entries
→ 10 seconds
```

**With checkpoint (every 10,000):**

```
Load checkpoint + replay 10,000 entries
→ 0.1 seconds
```

**Improvement:** 100x faster!

---

### Space Usage

**Log size:**

```
1000 ops/sec × 100 bytes/op = 100 KB/sec
→ 360 MB/hour
→ 8.6 GB/day
```

**With checkpointing:**

```
Checkpoint every hour
→ Keep only last hour
→ ~360 MB max
```

---

## WAL in Different Databases

| Database     | WAL Name   | Location       | Format |
| ------------ | ---------- | -------------- | ------ |
| PostgreSQL   | WAL        | pg_wal/        | Binary |
| MySQL InnoDB | Redo Log   | ib_logfile\*   | Binary |
| SQLite       | WAL        | \*-wal         | Binary |
| Redis        | AOF        | appendonly.aof | Text   |
| MongoDB      | Oplog      | local.oplog.rs | BSON   |
| Cassandra    | Commit Log | commitlog/     | Binary |

---

## When to Use WAL

**Good fit:**

- ✓ Need durability guarantees
- ✓ Crash recovery required
- ✓ ACID compliance needed
- ✓ Write-heavy workloads
- ✓ Sequential I/O preferred

**Poor fit:**

- ✗ Read-only workloads
- ✗ No durability needed (cache)
- ✗ Extremely high write rates (might need batching)
- ✗ Limited disk space

---

## Project Structure

```
write_ahead_log/
├── src/
│   ├── LogEntry.java           # Log entry with checksum
│   ├── WriteAheadLog.java      # WAL implementation
│   ├── Database.java           # Database with WAL
│   └── WALDemo.java            # Demonstrations
└── README.md
```

---

## Usage

### Basic WAL

```java
WriteAheadLog wal = new WriteAheadLog("data/wal.log");

// Write to WAL first
LogEntry entry = wal.append("PUT", "key1", "value1");

// Then modify data
data.put("key1", "value1");
```

### Crash Recovery

```java
// After crash
WriteAheadLog wal = new WriteAheadLog("data/wal.log");
List<LogEntry> entries = wal.readAllEntries();

// Replay entries
for (LogEntry entry : entries) {
    applyToData(entry);
}
```

### Checkpointing

```java
// Periodic checkpoint
if (operationCount % 100 == 0) {
    persistDataToDisk();
    wal.checkpoint(currentSequenceNumber);
}
```

---

## Running the Demo

```bash
# Compile
javac write_ahead_log/src/*.java

# Run
java -cp write_ahead_log/src WALDemo
```

---

## Interview Tips

**Common questions:**

1. **"What is Write-Ahead Log?"**

   - Log changes BEFORE modifying data
   - Ensures durability
   - Enables crash recovery

2. **"Why use WAL?"**

   - Durability (survives crashes)
   - Crash recovery (replay log)
   - Performance (sequential writes)
   - ACID compliance

3. **"How does crash recovery work?"**

   - Read WAL from disk
   - Replay all log entries
   - Restore consistent state

4. **"What is checkpointing?"**

   - Persist data to disk
   - Truncate old log entries
   - Prevents unbounded growth

5. **"WAL vs Shadow Paging?"**

   - WAL: Sequential writes, fast
   - Shadow Paging: Random writes, slow
   - WAL is industry standard

6. **"What is fsync?"**
   - Force data to disk
   - Ensures durability
   - Slower but necessary

**Key concepts to mention:**

- Write-ahead protocol
- Durability guarantees
- Crash recovery
- Checkpointing
- Sequential I/O
- fsync for durability
- Real-world examples (PostgreSQL, MySQL, Redis)
- ACID compliance
