# Event Sourcing Implementation (Java)

## What is Event Sourcing?

Event Sourcing is a pattern where state changes are stored as a sequence of events rather than storing just the current state. Instead of updating records, you append immutable events to an event log.

**Key concept:** Store what happened, not just the current state.

**Traditional approach:**
```
UPDATE accounts SET balance = 1500 WHERE id = 123
// Lost information: What was the old balance? Why did it change?
```

**Event Sourcing approach:**
```
Event 1: AccountCreated(balance=1000)
Event 2: MoneyDeposited(amount=500)
Event 3: MoneyWithdrawn(amount=200)
Event 4: MoneyDeposited(amount=200)
// Current balance = 1500 (derived from events)
// Complete history preserved!
```

**Why use Event Sourcing?**
- **Complete audit trail**: Know exactly what happened and when
- **Time travel**: Reconstruct state at any point in time
- **Event replay**: Rebuild state from events
- **Debugging**: Reproduce bugs by replaying events
- **Analytics**: Analyze historical data
- **CQRS**: Separate read and write models

**Real-world examples:**
- **Banking**: Transaction history (deposits, withdrawals)
- **E-commerce**: Order lifecycle (created, paid, shipped, delivered)
- **Version control**: Git commits are events
- **Accounting**: Double-entry bookkeeping (immutable ledger)
- **Event Storming**: Domain-driven design technique

---

## Core Concepts

### 1. Events

**What:** Immutable facts that happened in the past

**Characteristics:**
- Past tense naming (AccountCreated, MoneyDeposited)
- Immutable (cannot be changed)
- Append-only (never deleted)
- Timestamped
- Versioned

**Example:**
```java
public class MoneyDeposited extends Event {
    private final BigDecimal amount;
    private final String description;
    private final Instant timestamp;
    
    // Events are immutable - no setters!
}
```

---

### 2. Event Store

**What:** Append-only log of all events

**Operations:**
- Append event (write)
- Get events by aggregate (read)
- Get all events (projections)

**Example:**
```java
EventStore store = new EventStore();

// Append events
store.append(new AccountCreated("ACC-001", 1, "Alice", 1000));
store.append(new MoneyDeposited("ACC-001", 2, 500, "Salary"));

// Retrieve events
List<Event> events = store.getEvents("ACC-001");
```

**Key properties:**
- Append-only (no updates or deletes)
- Ordered by version
- Optimistic concurrency control
- Durable storage

---

### 3. Event Replay

**What:** Reconstruct current state by replaying events

**Process:**
```
1. Start with empty state
2. Load events from store
3. Apply each event in order
4. Result = current state
```

**Example:**
```java
BankAccount account = new BankAccount();
List<Event> events = eventStore.getEvents("ACC-001");

for (Event event : events) {
    account.apply(event);
}

// account now has current state
```

**Benefits:**
- No need to store current state
- Can reconstruct state at any point
- Time travel debugging
- Audit trail

---

### 4. Snapshots

**What:** Point-in-time state to optimize replay

**Problem:**
```
Account with 10,000 events
→ Replaying all events is slow
```

**Solution:**
```
Snapshot at event 5,000
→ Load snapshot + replay 5,000 events
→ 2x faster!
```

**Strategy:**
```java
// Create snapshot every N events
if (version % 100 == 0) {
    snapshotStore.save(new Snapshot(aggregateId, version, state));
}

// Load with snapshot
Snapshot snapshot = snapshotStore.get(aggregateId);
account.restore(snapshot);
account.replay(eventsAfterSnapshot);
```

**Trade-offs:**
- Faster replay vs more storage
- Typical interval: 50-100 events

---

### 5. CQRS (Command Query Responsibility Segregation)

**What:** Separate models for reads and writes

**Write Model (Commands):**
```java
// Optimized for business logic
account.deposit(500);  // Validates rules, appends events
```

**Read Model (Queries):**
```java
// Optimized for queries
projection.getBalance(accountId);  // Fast lookup
projection.getTotalBalance();      // Pre-aggregated
```

**Benefits:**
- Scale reads and writes independently
- Optimize each model separately
- Multiple read models for different views
- Eventual consistency

**Example:**
```java
// Write side
account.deposit(500);
eventStore.append(event);

// Read side (async)
projection.handleEvent(event);  // Update read model
```

---

## Event Sourcing Patterns

### 1. Aggregate

**What:** Entity that owns events

**Example:**
```java
public class BankAccount {
    private String accountId;
    private BigDecimal balance;
    private long version;
    
    // Commands (generate events)
    public void deposit(BigDecimal amount) {
        // Validate
        if (amount <= 0) throw new IllegalArgumentException();
        
        // Apply event
        applyEvent(new MoneyDeposited(accountId, version + 1, amount));
    }
    
    // Event handlers (update state)
    private void apply(MoneyDeposited event) {
        this.balance = this.balance.add(event.getAmount());
        this.version = event.getVersion();
    }
}
```

---

### 2. Optimistic Concurrency Control

**Problem:** Two users modify same aggregate simultaneously

**Solution:** Version-based conflict detection

**Example:**
```java
// User 1 loads account (version 5)
BankAccount account1 = repository.load("ACC-001");

// User 2 loads account (version 5)
BankAccount account2 = repository.load("ACC-001");

// User 1 deposits (version 5 → 6)
account1.deposit(500);
repository.save(account1);  // Success!

// User 2 withdraws (version 5 → 6)
account2.withdraw(200);
repository.save(account2);  // FAIL! Version conflict

// User 2 must reload and retry
account2 = repository.load("ACC-001");  // Now version 6
account2.withdraw(200);
repository.save(account2);  // Success! (version 6 → 7)
```

**Benefits:**
- No database locks
- Prevents lost updates
- Automatic conflict detection

---

### 3. Projections (Read Models)

**What:** Materialized views built from events

**Example:**
```java
public class AccountBalanceProjection {
    private Map<String, BigDecimal> balances = new HashMap<>();
    
    public void handleEvent(Event event) {
        if (event instanceof MoneyDeposited) {
            MoneyDeposited e = (MoneyDeposited) event;
            balances.merge(e.getAggregateId(), e.getAmount(), BigDecimal::add);
        }
        // ... handle other events
    }
    
    // Fast queries
    public BigDecimal getBalance(String accountId) {
        return balances.get(accountId);
    }
}
```

**Rebuilding projections:**
```java
// Rebuild from scratch
projection.clear();
List<Event> allEvents = eventStore.getAllEvents();
for (Event event : allEvents) {
    projection.handleEvent(event);
}
```

**Benefits:**
- Optimized for specific queries
- Can have multiple projections
- Can rebuild anytime
- Eventual consistency

---

## Real-World Scenarios

### Scenario 1: Banking System

**Requirements:**
- Track all transactions
- Audit trail for compliance
- Dispute resolution
- Balance calculation

**Event Sourcing Solution:**
```java
Events:
- AccountCreated(holder, initialBalance)
- MoneyDeposited(amount, description)
- MoneyWithdrawn(amount, description)
- AccountClosed(reason)

Benefits:
✓ Complete transaction history
✓ Can prove what happened
✓ Reconstruct balance at any date
✓ Audit trail for regulators
```

**Example:**
```java
// Customer disputes: "I didn't withdraw $500 on Jan 15"
List<Event> events = eventStore.getEvents("ACC-123");
for (Event event : events) {
    if (event.getTimestamp().equals("2024-01-15") && 
        event instanceof MoneyWithdrawn) {
        // Found the transaction!
        // Show customer: timestamp, amount, description, IP address
    }
}
```

---

### Scenario 2: E-commerce Order

**Requirements:**
- Order lifecycle tracking
- Inventory management
- Shipping updates
- Refunds and cancellations

**Event Sourcing Solution:**
```java
Events:
- OrderCreated(items, total)
- PaymentReceived(amount, method)
- OrderShipped(trackingNumber)
- OrderDelivered(signature)
- OrderCancelled(reason)
- RefundIssued(amount)

Benefits:
✓ Complete order history
✓ Know exactly what happened
✓ Customer service can see timeline
✓ Analytics on order flow
```

---

### Scenario 3: Collaborative Document Editing

**Requirements:**
- Multiple users editing
- Version history
- Undo/redo
- Conflict resolution

**Event Sourcing Solution:**
```java
Events:
- DocumentCreated(title, author)
- TextInserted(position, text, userId)
- TextDeleted(position, length, userId)
- TextFormatted(range, style, userId)

Benefits:
✓ Complete edit history
✓ Can replay to any version
✓ Undo = replay without event
✓ Conflict resolution via operational transform
```

---

### Scenario 4: IoT Sensor Data

**Requirements:**
- Time-series data
- Historical analysis
- Anomaly detection
- Replay for ML training

**Event Sourcing Solution:**
```java
Events:
- TemperatureRecorded(value, timestamp)
- HumidityRecorded(value, timestamp)
- AlertTriggered(type, threshold)

Benefits:
✓ Never lose data
✓ Replay for analysis
✓ Train ML models on historical data
✓ Detect patterns over time
```

---

## Advanced Patterns

### 1. Sagas (Long-Running Transactions)

**Problem:** Distributed transaction across multiple aggregates

**Solution:** Saga with compensating events

**Example:**
```java
// Book flight saga
Events:
1. FlightBooked(flightId, seats)
2. PaymentProcessed(amount)
3. ConfirmationSent(email)

// If payment fails:
4. FlightBookingCancelled(flightId)  // Compensating event
```

---

### 2. Event Upcasting

**Problem:** Event schema changes over time

**Solution:** Transform old events to new format

**Example:**
```java
// Old event
MoneyDeposited(amount)

// New event (added currency)
MoneyDeposited(amount, currency)

// Upcaster
if (event.version == 1) {
    return new MoneyDeposited(event.amount, "USD");  // Default currency
}
```

---

### 3. Event Versioning

**Strategy 1: Multiple event versions**
```java
MoneyDepositedV1(amount)
MoneyDepositedV2(amount, currency)
```

**Strategy 2: Weak schema**
```java
{
  "type": "MoneyDeposited",
  "version": 2,
  "amount": 500,
  "currency": "USD"  // Optional field
}
```

---

### 4. Temporal Queries

**Query state at specific time:**
```java
public BankAccount getStateAt(String accountId, Instant timestamp) {
    List<Event> events = eventStore.getEvents(accountId);
    BankAccount account = new BankAccount();
    
    for (Event event : events) {
        if (event.getTimestamp().isAfter(timestamp)) {
            break;  // Stop at target time
        }
        account.apply(event);
    }
    
    return account;
}
```

---

## Common Pitfalls

### 1. Storing Mutable Data in Events

```java
// BAD: Storing reference to mutable object
public class OrderCreated extends Event {
    private Customer customer;  // Customer can change!
}

// GOOD: Store immutable snapshot
public class OrderCreated extends Event {
    private String customerId;
    private String customerName;  // Snapshot at order time
    private String customerEmail;
}
```

---

### 2. Large Events

```java
// BAD: Huge event
public class DocumentUpdated extends Event {
    private String entireDocument;  // 10MB!
}

// GOOD: Delta events
public class TextInserted extends Event {
    private int position;
    private String text;  // Only the change
}
```

---

### 3. No Snapshots

```java
// BAD: Replay 100,000 events every time
BankAccount account = new BankAccount();
account.replay(eventStore.getEvents(accountId));  // Slow!

// GOOD: Use snapshots
Snapshot snapshot = snapshotStore.get(accountId);
account.restore(snapshot);
account.replay(eventStore.getEventsAfter(accountId, snapshot.version));
```

---

### 4. Synchronous Projections

```java
// BAD: Update projection synchronously
eventStore.append(event);
projection.handleEvent(event);  // Blocks write!

// GOOD: Async projection updates
eventStore.append(event);
eventBus.publish(event);  // Async
// Projection subscribes to event bus
```

---

## Performance Considerations

### Event Store Performance

**Write:**
```
Append-only → Fast writes
No updates → No locks
Sequential I/O → Disk-friendly
```

**Read:**
```
Without snapshot: O(n) events
With snapshot: O(n - snapshot_version)
```

**Optimization:**
```java
// Snapshot every 100 events
if (version % 100 == 0) {
    createSnapshot();
}

// Result:
// Without: Replay 10,000 events
// With: Load snapshot + replay 100 events
// 100x faster!
```

---

### Projection Performance

**Strategy 1: In-memory**
```java
Map<String, BigDecimal> balances = new HashMap<>();
// Fast but limited by RAM
```

**Strategy 2: Database**
```java
// Store in PostgreSQL/MongoDB
// Slower but scalable
```

**Strategy 3: Cache**
```java
// Redis cache + database
// Fast reads, durable storage
```

---

## Event Sourcing vs Traditional

| Aspect | Traditional | Event Sourcing |
|--------|------------|----------------|
| Storage | Current state | Event log |
| Updates | UPDATE query | Append event |
| History | Lost | Complete |
| Audit | Separate log | Built-in |
| Debugging | Hard | Easy (replay) |
| Complexity | Low | High |
| Queries | Fast | Need projections |

---

## When to Use Event Sourcing

**Good fit:**
- ✓ Audit trail required (banking, healthcare)
- ✓ Complex business logic
- ✓ Temporal queries needed
- ✓ Event-driven architecture
- ✓ CQRS benefits desired

**Poor fit:**
- ✗ Simple CRUD applications
- ✗ No audit requirements
- ✗ Team unfamiliar with pattern
- ✗ Frequent schema changes
- ✗ Complex queries on write model

---

## Project Structure

```
event_sourcing/
├── src/
│   ├── Event.java                      # Base event class
│   ├── BankAccountEvents.java          # Domain events
│   ├── EventStore.java                 # Event storage
│   ├── BankAccount.java                # Aggregate
│   ├── Snapshot.java                   # Snapshot model
│   ├── SnapshotStore.java              # Snapshot storage
│   ├── BankAccountRepository.java      # Repository
│   ├── BankAccountState.java           # Serializable state
│   ├── AccountBalanceProjection.java   # Read model (CQRS)
│   └── EventSourcingDemo.java          # Demonstrations
└── README.md
```

---

## Usage

### Basic Event Sourcing
```java
EventStore eventStore = new EventStore();
SnapshotStore snapshotStore = new SnapshotStore(5);
BankAccountRepository repository = new BankAccountRepository(eventStore, snapshotStore);

// Create account
BankAccount account = new BankAccount();
account.createAccount("ACC-001", "Alice", new BigDecimal("1000"));
repository.save(account);

// Perform transactions
account.deposit(new BigDecimal("500"), "Salary");
account.withdraw(new BigDecimal("200"), "Rent");
repository.save(account);

// Load account (with event replay)
BankAccount loaded = repository.load("ACC-001");
```

### CQRS with Projections
```java
AccountBalanceProjection projection = new AccountBalanceProjection();

// Build read model from events
List<Event> events = eventStore.getAllEvents();
projection.rebuild(events);

// Fast queries
BigDecimal balance = projection.getBalance("ACC-001");
BigDecimal totalBalance = projection.getTotalBalance();
```

---

## Running the Demo

```bash
# Compile
javac event_sourcing/src/*.java

# Run
java -cp event_sourcing/src EventSourcingDemo
```

---

## Interview Tips

**Common questions:**

1. **"What is Event Sourcing?"**
   - Store state changes as events, not current state
   - Append-only event log
   - Reconstruct state by replaying events

2. **"Why use Event Sourcing?"**
   - Complete audit trail
   - Time travel (reconstruct past state)
   - Event replay for debugging
   - CQRS benefits

3. **"What are the challenges?"**
   - Complexity (learning curve)
   - Event schema evolution
   - Query performance (need projections)
   - Eventual consistency

4. **"What are snapshots?"**
   - Point-in-time state to optimize replay
   - Trade-off: storage vs performance
   - Typical interval: 50-100 events

5. **"Event Sourcing vs CQRS?"**
   - Event Sourcing: How you store data (events)
   - CQRS: How you separate reads/writes
   - Often used together but independent

6. **"How do you handle schema changes?"**
   - Event versioning
   - Upcasting (transform old events)
   - Weak schema (optional fields)

**Key concepts to mention:**
- Immutable events
- Append-only log
- Event replay
- Snapshots for performance
- CQRS pattern
- Optimistic concurrency
- Projections (read models)
- Real-world examples (banking, Git)
