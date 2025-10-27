# Leader Election Implementation (Java - Raft)

## What is Leader Election?

Leader Election is a distributed systems pattern where nodes in a cluster automatically elect one node as the leader to coordinate activities. This ensures there's always a single authority making decisions.

**Key concept:** Automatically elect one leader from multiple nodes to avoid conflicts.

**Without Leader Election:**
```
Node A: "I'll process this"
Node B: "I'll process this"
Node C: "I'll process this"
→ Conflicts, duplicate work, inconsistency
```

**With Leader Election:**
```
Node A: LEADER (coordinates)
Node B: FOLLOWER (follows leader)
Node C: FOLLOWER (follows leader)
→ Single source of truth, no conflicts
```

**Why use Leader Election?**
- **Single authority**: One node makes decisions
- **Automatic failover**: New leader elected if current fails
- **Prevents split-brain**: Only one leader at a time
- **Coordination**: Leader coordinates distributed operations
- **Consistency**: Single point of decision-making

**Real-world examples:**
- **Kubernetes**: etcd uses Raft for leader election
- **Consul**: Service discovery with Raft consensus
- **MongoDB**: Replica set primary election
- **Kafka**: Controller election
- **ZooKeeper**: Leader election service
- **CockroachDB**: Distributed SQL with Raft

---

## Raft Consensus Algorithm

Raft is a consensus algorithm designed to be understandable. It's used for leader election and log replication.

### Core Principles

1. **Strong Leader**: All changes go through leader
2. **Leader Election**: Automatic election with majority votes
3. **Safety**: At most one leader per term
4. **Log Replication**: Leader replicates log to followers

---

## Node Roles

### 1. FOLLOWER

**What:** Normal node that follows the leader

**Behavior:**
- Receives heartbeats from leader
- Votes in elections
- Redirects requests to leader

**Transition:**
- If no heartbeat → become CANDIDATE

```
FOLLOWER
  ↓ (election timeout)
CANDIDATE
```

---

### 2. CANDIDATE

**What:** Node competing to become leader

**Behavior:**
- Increments term
- Votes for self
- Requests votes from other nodes
- Needs majority to win

**Transition:**
- If gets majority → become LEADER
- If another wins → become FOLLOWER
- If timeout → start new election

```
CANDIDATE
  ↓ (majority votes)
LEADER

  ↓ (another wins)
FOLLOWER

  ↓ (timeout)
CANDIDATE (new term)
```

---

### 3. LEADER

**What:** Elected coordinator

**Behavior:**
- Sends periodic heartbeats
- Coordinates all operations
- Replicates log to followers

**Transition:**
- If discovers higher term → become FOLLOWER
- If fails → followers elect new leader

```
LEADER
  ↓ (failure)
FOLLOWERS elect new LEADER
```

---

## Election Process

### Step-by-Step

**1. Initial State: All FOLLOWERS**
```
Node 1: FOLLOWER
Node 2: FOLLOWER
Node 3: FOLLOWER
```

**2. Election Timeout**
```
Node 2: No heartbeat received
Node 2: Become CANDIDATE
Node 2: Increment term to 1
Node 2: Vote for self (1 vote)
```

**3. Request Votes**
```
Node 2 → Node 1: "Vote for me (term 1)"
Node 2 → Node 3: "Vote for me (term 1)"
```

**4. Nodes Vote**
```
Node 1: "I vote for Node 2"
Node 3: "I vote for Node 2"
```

**5. Majority Achieved**
```
Node 2: Received 3/3 votes
Node 2: Become LEADER
```

**6. Send Heartbeats**
```
Leader (Node 2) → All: "I'm the leader"
```

---

## Terms

**What:** Logical clock that increments with each election

**Purpose:**
- Detect stale information
- Prevent old leaders from causing issues
- Order events

**Example:**
```
Term 1: Node 2 is leader
Term 2: Node 1 is leader (Node 2 failed)
Term 3: Node 3 is leader (Node 1 failed)
```

**Rules:**
- Each term has at most one leader
- Nodes reject messages from lower terms
- Nodes update to higher terms

---

## Majority Quorum

**Formula:** (N / 2) + 1

**Examples:**
```
3 nodes: Need 2 votes (can tolerate 1 failure)
5 nodes: Need 3 votes (can tolerate 2 failures)
7 nodes: Need 4 votes (can tolerate 3 failures)
```

**Why majority?**
- Prevents split-brain
- Ensures consistency
- Allows progress with failures

---

## Split-Brain Prevention

**Problem:** Network partition creates two groups

**Example:**
```
5 nodes split into:
  Group A: Node 1, Node 2 (2 nodes)
  Group B: Node 3, Node 4, Node 5 (3 nodes)
```

**Without majority rule:**
```
Group A: Elects Node 1 as leader
Group B: Elects Node 3 as leader
→ TWO LEADERS! (split-brain)
```

**With majority rule:**
```
Group A: Cannot elect (only 2/5 votes)
Group B: Can elect (3/5 votes = majority)
→ ONE LEADER! (Node 3)
```

**Result:** Split-brain prevented!

---

## Heartbeats

**What:** Periodic messages from leader to followers

**Purpose:**
- Prove leader is alive
- Prevent unnecessary elections
- Maintain authority

**Timing:**
```
Heartbeat interval: 50ms
Election timeout: 150-300ms (randomized)
```

**Why randomized timeout?**
- Prevents split votes
- Reduces election conflicts
- One node likely times out first

---

## Election Scenarios

### Scenario 1: Normal Election

**Initial:** 3 nodes, no leader

**Process:**
```
1. Node 2 times out first
2. Node 2 becomes CANDIDATE (term 1)
3. Node 2 requests votes
4. Node 1 votes for Node 2
5. Node 3 votes for Node 2
6. Node 2 gets majority (3/3)
7. Node 2 becomes LEADER
8. Node 2 sends heartbeats
```

**Result:** Node 2 is leader

---

### Scenario 2: Leader Failure

**Initial:** Node 2 is leader

**Process:**
```
1. Node 2 crashes (stops heartbeats)
2. Followers timeout (no heartbeats)
3. Node 1 becomes CANDIDATE (term 2)
4. Node 1 requests votes
5. Node 3 votes for Node 1
6. Node 1 gets majority (2/2 alive)
7. Node 1 becomes LEADER
8. Node 1 sends heartbeats
```

**Result:** Automatic failover to Node 1

---

### Scenario 3: Split Vote

**Initial:** 3 nodes, no leader

**Process:**
```
1. Node 1 and Node 2 timeout simultaneously
2. Both become CANDIDATES (term 1)
3. Node 1 votes for self
4. Node 2 votes for self
5. Node 3 votes for Node 1
6. Node 1: 2 votes (self + Node 3)
7. Node 2: 1 vote (self)
8. No majority! (need 2/3)
9. Timeout, start new election (term 2)
10. Node 1 times out first (random)
11. Node 1 wins term 2
```

**Result:** Random timeout prevents repeated splits

---

## Real-World Scenarios

### Scenario 1: Kubernetes etcd

**Problem:**
- Kubernetes needs consistent configuration
- Multiple API servers
- Need single source of truth

**Solution: Raft Leader Election**
```
etcd cluster (5 nodes):
- Node 1: LEADER (handles writes)
- Node 2: FOLLOWER (replicates)
- Node 3: FOLLOWER (replicates)
- Node 4: FOLLOWER (replicates)
- Node 5: FOLLOWER (replicates)

If leader fails:
- Automatic election
- New leader elected
- Kubernetes continues operating
```

**Benefits:**
- High availability
- Automatic failover
- Consistent configuration

---

### Scenario 2: MongoDB Replica Set

**Problem:**
- Need primary for writes
- Secondaries for reads
- Automatic failover

**Solution: Election Protocol**
```
Replica Set (3 nodes):
- Primary: Handles writes
- Secondary 1: Replicates data
- Secondary 2: Replicates data

If primary fails:
- Secondaries detect failure
- Election triggered
- New primary elected
- Applications reconnect
```

**Election factors:**
- Priority (configurable)
- Data freshness
- Network latency

---

### Scenario 3: Kafka Controller

**Problem:**
- Need coordinator for partition assignment
- Manage broker failures
- Coordinate rebalancing

**Solution: ZooKeeper Leader Election**
```
Kafka Cluster:
- Broker 1: Controller (leader)
- Broker 2: Regular broker
- Broker 3: Regular broker

Controller responsibilities:
- Partition leader election
- Broker failure detection
- Metadata management

If controller fails:
- ZooKeeper detects failure
- New controller elected
- Cluster continues operating
```

---

## Advanced Patterns

### 1. Pre-Vote

**Problem:** Disrupted node causes unnecessary elections

**Solution:** Check if election would succeed before starting

**Process:**
```
1. Node times out
2. Send pre-vote request
3. If majority would vote → start real election
4. If not → don't disrupt current leader
```

**Benefit:** Reduces unnecessary elections

---

### 2. Leadership Transfer

**Problem:** Need to gracefully shutdown leader

**Solution:** Transfer leadership before shutdown

**Process:**
```
1. Leader stops accepting new requests
2. Leader replicates all logs
3. Leader sends TimeoutNow to follower
4. Follower immediately starts election
5. Follower becomes new leader
6. Old leader shuts down
```

**Benefit:** Zero downtime

---

### 3. Learner Nodes

**Problem:** New node joining causes availability issues

**Solution:** Add as learner first (non-voting)

**Process:**
```
1. Add node as learner
2. Learner catches up on logs
3. Once caught up, promote to voter
4. Now participates in elections
```

**Benefit:** Doesn't affect quorum during catch-up

---

## Common Pitfalls

### 1. Fixed Election Timeout

```java
// BAD: All nodes timeout simultaneously
electionTimeout = 1000ms;  // Fixed

// GOOD: Randomized timeout
electionTimeout = 150 + random(150)ms;  // 150-300ms
```

**Impact:** Split votes, repeated elections

---

### 2. Too Short Heartbeat Interval

```java
// BAD: Too frequent
heartbeatInterval = 10ms;

// GOOD: Reasonable interval
heartbeatInterval = 50ms;
```

**Impact:** Network congestion, CPU overhead

---

### 3. No Term Checking

```java
// BAD: Accept any message
handleMessage(message);

// GOOD: Check term
if (message.term < currentTerm) {
    reject(message);
}
```

**Impact:** Old leader causes inconsistency

---

### 4. Even Number of Nodes

```java
// BAD: 4 nodes
// Split: 2-2 (no majority possible)

// GOOD: 5 nodes
// Split: 2-3 (majority possible)
```

**Impact:** Cannot make progress in partition

---

## Performance Characteristics

### Election Time

**Formula:** O(election_timeout + network_latency)

**Example:**
```
Election timeout: 150-300ms
Network latency: 10ms
Total: ~160-310ms
```

---

### Heartbeat Overhead

**Per second:** N × (heartbeat_rate)

**Example:**
```
5 nodes, 50ms heartbeat
→ 20 heartbeats/second per node
→ 80 messages/second total (4 followers)
```

---

### Fault Tolerance

**Formula:** Can tolerate (N-1)/2 failures

**Examples:**
```
3 nodes: Tolerate 1 failure
5 nodes: Tolerate 2 failures
7 nodes: Tolerate 3 failures
```

---

## When to Use Leader Election

**Good fit:**
- ✓ Need single coordinator
- ✓ Distributed system
- ✓ Automatic failover required
- ✓ Strong consistency needed
- ✓ 3+ nodes

**Poor fit:**
- ✗ Single node system
- ✗ Peer-to-peer (no leader needed)
- ✗ Eventual consistency acceptable
- ✗ 2 nodes (no majority possible)

---

## Project Structure

```
leader_election/
├── src/
│   ├── Node.java                   # Node representation
│   ├── NodeRole.java               # FOLLOWER/CANDIDATE/LEADER
│   ├── VoteRequest.java            # Vote request message
│   ├── VoteResponse.java           # Vote response message
│   ├── Heartbeat.java              # Heartbeat message
│   ├── RaftLeaderElection.java    # Main Raft implementation
│   └── LeaderElectionDemo.java    # Demonstrations
└── README.md
```

---

## Usage

### Basic Leader Election
```java
// Create node
Node node = new Node(1, "192.168.1.1:8001");

// Create cluster
List<Node> cluster = Arrays.asList(node2, node3);

// Create Raft instance
RaftLeaderElection raft = new RaftLeaderElection(
    node,
    cluster,
    150,    // min election timeout (ms)
    300,    // max election timeout (ms)
    50      // heartbeat interval (ms)
);

// Start election protocol
raft.start();
```

### Handle Leader Failure
```java
// Simulate failure
raft.simulateLeaderFailure();

// New leader automatically elected
Integer newLeader = raft.getCurrentLeader();
```

---

## Running the Demo

```bash
# Compile
javac leader_election/src/*.java

# Run
java -cp leader_election/src LeaderElectionDemo
```

---

## Interview Tips

**Common questions:**

1. **"What is Leader Election?"**
   - Process of electing one node as coordinator
   - Automatic failover if leader fails
   - Prevents split-brain with majority voting

2. **"Why use Leader Election?"**
   - Single authority for decisions
   - Automatic failover
   - Prevents conflicts
   - Ensures consistency

3. **"Explain Raft election process"**
   - Nodes start as FOLLOWERS
   - Timeout → become CANDIDATE
   - Request votes from others
   - Majority votes → become LEADER
   - Leader sends heartbeats

4. **"What is split-brain?"**
   - Two leaders elected simultaneously
   - Causes inconsistency
   - Prevented by majority quorum

5. **"How does Raft prevent split-brain?"**
   - Requires majority votes (N/2 + 1)
   - Network partition cannot have two majorities
   - Only one leader possible

6. **"What is a term in Raft?"**
   - Logical clock
   - Increments with each election
   - Detects stale information
   - At most one leader per term

**Key concepts to mention:**
- Three roles (FOLLOWER, CANDIDATE, LEADER)
- Majority quorum
- Terms and heartbeats
- Split-brain prevention
- Automatic failover
- Real-world examples (etcd, MongoDB, Kafka)
- Randomized timeouts
