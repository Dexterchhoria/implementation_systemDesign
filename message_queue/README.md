# Message Queue Implementation (Java)

## What is a Message Queue?

A message queue is an asynchronous communication mechanism that allows services to send and receive messages without being directly connected. Think of it as a post office - you drop off a letter (message), and the recipient picks it up later.

**Key concept:** Decoupling - Producer and consumer don't need to be online at the same time.

**Why do we need message queues?**
- **Asynchronous processing**: Don't block user while processing
- **Decoupling**: Services don't need to know about each other
- **Load leveling**: Handle traffic spikes by queuing requests
- **Reliability**: Messages persist even if consumer is down
- **Scalability**: Add more consumers to process faster
- **Fault tolerance**: Retry failed messages

**Real-world examples:**
- **RabbitMQ**: Popular open-source message broker
- **Apache Kafka**: High-throughput distributed streaming platform
- **AWS SQS**: Managed message queue service
- **Redis Pub/Sub**: Lightweight messaging
- **Google Cloud Pub/Sub**: Global messaging service

**Common use cases:**
- Email sending (don't block user signup)
- Image processing (resize, thumbnail generation)
- Order processing (payment, inventory, shipping)
- Log aggregation (collect logs from multiple servers)
- Event-driven architectures (microservices communication)

---

## Core Concepts

### 1. Producer
- Sends messages to the queue
- Doesn't wait for processing
- Returns immediately after enqueue

### 2. Consumer
- Receives messages from the queue
- Processes messages
- Acknowledges completion

### 3. Message
- Data payload (JSON, XML, binary)
- Metadata (timestamp, priority, retry count)
- Unique ID

### 4. Queue
- FIFO (First In First Out) by default
- Stores messages until consumed
- Persists to disk (durability)

---

## Message Queue Patterns

### 1. Point-to-Point (Queue)

**How it works:**
- One producer → One queue → One consumer
- Each message consumed by exactly one consumer
- Message deleted after consumption

**Example:**
```
Producer → [Queue] → Consumer
           [Msg1]
           [Msg2]
           [Msg3]
```

**Use cases:**
- Task distribution (job queue)
- Load balancing across workers
- Order processing

**Pros:**
- Simple model
- Guaranteed delivery to one consumer
- Load balancing built-in

**Cons:**
- Single point of failure (queue)
- No message broadcasting

---

### 2. Publish-Subscribe (Pub/Sub)

**How it works:**
- One publisher → Multiple subscribers
- Each message delivered to ALL subscribers
- Message not deleted until all subscribers consume

**Example:**
```
Publisher → [Topic] → Subscriber 1
                   → Subscriber 2
                   → Subscriber 3
```

**Use cases:**
- Event notifications (user signup → email, analytics, CRM)
- Real-time updates (stock prices, sports scores)
- Logging (one log → multiple consumers)

**Pros:**
- Broadcast to multiple consumers
- Loose coupling
- Easy to add new subscribers

**Cons:**
- More complex
- Higher resource usage

---

### 3. Request-Reply

**How it works:**
- Producer sends request with reply queue
- Consumer processes and sends response
- Producer waits for response

**Example:**
```
Client → [Request Queue] → Server
       ← [Reply Queue]   ←
```

**Use cases:**
- RPC (Remote Procedure Call)
- Microservices communication
- Synchronous-like behavior over async queue

---

### 4. Priority Queue

**How it works:**
- Messages have priority levels
- High priority messages processed first
- Within same priority, FIFO order

**Example:**
```
Queue:
[High Priority: Msg1]
[High Priority: Msg2]
[Low Priority: Msg3]
[Low Priority: Msg4]

Consumer gets: Msg1, Msg2, Msg3, Msg4
```

**Use cases:**
- Critical alerts vs regular logs
- Premium users vs free users
- Urgent orders vs standard orders

---

## Message Delivery Guarantees

### 1. At-Most-Once
- Message delivered 0 or 1 times
- May lose messages
- Fastest, no acknowledgment needed

**Use case:** Metrics, logs (losing some is acceptable)

### 2. At-Least-Once
- Message delivered 1 or more times
- May duplicate messages
- Requires acknowledgment

**Use case:** Most common, acceptable with idempotent operations

### 3. Exactly-Once
- Message delivered exactly 1 time
- Hardest to implement
- Requires distributed transactions

**Use case:** Financial transactions, critical operations

---

## Key Features

### 1. Message Acknowledgment

**How it works:**
```
1. Consumer receives message
2. Consumer processes message
3. Consumer sends ACK (acknowledgment)
4. Queue deletes message

If no ACK received (timeout), message requeued
```

**Types:**
- **Auto-ACK**: Acknowledge immediately on receive (fast but risky)
- **Manual-ACK**: Acknowledge after processing (safe but slower)

### 2. Dead Letter Queue (DLQ)

**Problem:** What if a message fails repeatedly?

**Solution:** After N retries, move to DLQ for manual inspection

**Example:**
```
Main Queue → [Msg fails 3 times] → Dead Letter Queue
```

**Use case:** Debugging, manual intervention

### 3. Message TTL (Time To Live)

**Problem:** Old messages may be irrelevant

**Solution:** Set expiration time, auto-delete after TTL

**Example:**
```
Message: "Flash sale ends in 1 hour"
TTL: 1 hour
After 1 hour: Message deleted
```

### 4. Message Persistence

**Problem:** Queue crashes, messages lost

**Solution:** Write messages to disk before acknowledging

**Trade-off:** Durability vs Performance

---

## System Design Considerations

### 1. Throughput

**Factors:**
- Message size
- Persistence (disk I/O)
- Network latency
- Consumer processing speed

**Optimization:**
- Batch processing
- Compression
- In-memory queues (non-persistent)

### 2. Latency

**Components:**
- Enqueue time
- Queue wait time
- Dequeue time
- Processing time

**Optimization:**
- Priority queues
- Multiple consumers
- Pre-fetching

### 3. Scalability

**Horizontal scaling:**
- Multiple queue instances (sharding)
- Multiple consumers (parallel processing)
- Partitioning by key

**Example:**
```
Producer → Queue Shard 1 → Consumer Group 1
        → Queue Shard 2 → Consumer Group 2
        → Queue Shard 3 → Consumer Group 3
```

### 4. Ordering Guarantees

**Problem:** Messages processed out of order

**Solutions:**
- Single consumer (slow)
- Partition by key (user_id, order_id)
- Sequence numbers

**Example:**
```
User A messages → Partition 1 → Consumer 1 (ordered)
User B messages → Partition 2 → Consumer 2 (ordered)
```

---

## Real-World Scenarios

### Scenario 1: E-commerce Order Processing
**Requirements:**
- User places order
- Process payment, update inventory, send email
- Don't block user (fast response)

**Solution: Point-to-Point Queue**

**Flow:**
```
1. User clicks "Buy" → API returns immediately
2. Order message → Queue
3. Worker 1: Process payment
4. Worker 2: Update inventory
5. Worker 3: Send confirmation email
```

**Why?**
- Asynchronous (user doesn't wait)
- Reliable (retry on failure)
- Scalable (add more workers)

---

### Scenario 2: Social Media Notifications
**Requirements:**
- User posts update
- Notify followers, update timeline, analytics
- Multiple actions for one event

**Solution: Pub/Sub**

**Flow:**
```
User posts → [Topic: user.posted]
          → Subscriber 1: Send notifications
          → Subscriber 2: Update timelines
          → Subscriber 3: Analytics
```

**Why?**
- Broadcast to multiple services
- Easy to add new features (new subscriber)
- Decoupled services

---

### Scenario 3: Video Processing Pipeline
**Requirements:**
- User uploads video
- Transcode to multiple formats (720p, 1080p, 4K)
- Generate thumbnails
- Extract metadata

**Solution: Priority Queue + Pub/Sub**

**Flow:**
```
Upload → [High Priority: Thumbnail] → Fast processing
      → [Low Priority: 4K transcode] → Slow processing
      → [Topic: video.processed] → Notify user
```

**Why?**
- Priority (thumbnail first for preview)
- Long-running tasks (transcoding)
- Notification when complete

---

### Scenario 4: Log Aggregation
**Requirements:**
- 1000 servers generate logs
- Centralized log storage
- Real-time monitoring

**Solution: Pub/Sub + Batching**

**Flow:**
```
Server 1 → [Topic: logs] → Subscriber 1: Elasticsearch
Server 2 →                → Subscriber 2: S3 (archive)
Server 3 →                → Subscriber 3: Alerting
```

**Why?**
- High throughput (batching)
- Multiple consumers (storage, monitoring)
- Decoupled (add new log consumers easily)

---

## Comparison with Other Systems

### Message Queue vs Database
| Feature | Message Queue | Database |
|---------|---------------|----------|
| Purpose | Async communication | Data storage |
| Persistence | Temporary | Permanent |
| Consumption | Delete after read | Read multiple times |
| Ordering | FIFO | No guarantee |
| Use case | Task processing | Data retrieval |

### Message Queue vs REST API
| Feature | Message Queue | REST API |
|---------|---------------|----------|
| Communication | Async | Sync |
| Coupling | Loose | Tight |
| Reliability | High (retry) | Low (timeout) |
| Scalability | High | Medium |
| Use case | Background jobs | Real-time requests |

---

## Popular Message Queue Systems

### 1. RabbitMQ
- **Type:** Traditional message broker
- **Protocol:** AMQP
- **Features:** Routing, clustering, management UI
- **Use case:** General-purpose messaging

### 2. Apache Kafka
- **Type:** Distributed streaming platform
- **Protocol:** Custom
- **Features:** High throughput, partitioning, replay
- **Use case:** Event streaming, log aggregation

### 3. AWS SQS
- **Type:** Managed queue service
- **Protocol:** HTTP/HTTPS
- **Features:** Serverless, auto-scaling, DLQ
- **Use case:** AWS ecosystem, simple queuing

### 4. Redis Pub/Sub
- **Type:** In-memory messaging
- **Protocol:** Redis protocol
- **Features:** Fast, simple, no persistence
- **Use case:** Real-time notifications, caching

---

## Implementation Patterns

### 1. Competing Consumers
```
Queue → Consumer 1
     → Consumer 2
     → Consumer 3

Each message consumed by ONE consumer
Load balanced automatically
```

### 2. Message Router
```
Message → Router (check type)
       → Queue A (if type = email)
       → Queue B (if type = sms)
       → Queue C (if type = push)
```

### 3. Saga Pattern (Distributed Transactions)
```
Order Service → [Queue] → Payment Service
             ← [Queue] ← (success/failure)
             → [Queue] → Inventory Service
             ← [Queue] ← (success/failure)

If any fails, compensating transactions
```

---

## Project Structure

```
message_queue/
├── src/
│   ├── Message.java
│   ├── MessageQueue.java (interface)
│   ├── SimpleQueue.java (FIFO)
│   ├── PriorityQueue.java
│   ├── PubSubQueue.java
│   ├── Producer.java
│   ├── Consumer.java
│   └── MessageQueueDemo.java
└── README.md
```

---

## Usage

```java
// Simple FIFO Queue
MessageQueue queue = new SimpleQueue();

// Producer
Producer producer = new Producer(queue);
producer.send(new Message("task-1", "Process order #123"));

// Consumer
Consumer consumer = new Consumer(queue);
Message msg = consumer.receive();
consumer.acknowledge(msg);
```

---

## Interview Tips

**Common questions:**

1. **"What's the difference between message queue and database?"**
   - Queue: Temporary, async, delete after read
   - Database: Permanent, sync, read multiple times
   - Queue for communication, DB for storage

2. **"How do you handle message failures?"**
   - Retry with exponential backoff
   - Dead Letter Queue after N retries
   - Idempotent operations (safe to retry)

3. **"What's the difference between queue and pub/sub?"**
   - Queue: One message → One consumer
   - Pub/Sub: One message → Multiple subscribers
   - Queue for task distribution, Pub/Sub for broadcasting

4. **"How do you guarantee message ordering?"**
   - Single consumer (slow)
   - Partition by key (user_id, order_id)
   - Sequence numbers + reordering

5. **"What's at-least-once vs exactly-once delivery?"**
   - At-least-once: May duplicate (requires idempotency)
   - Exactly-once: No duplicates (hard to implement)
   - Most systems use at-least-once

6. **"How do you scale a message queue?"**
   - Multiple consumers (parallel processing)
   - Sharding/partitioning (multiple queues)
   - Batching (process multiple messages together)

**Key concepts to mention:**
- Asynchronous communication
- Decoupling services
- Reliability (retry, DLQ)
- Scalability (multiple consumers)
- Delivery guarantees (at-least-once, exactly-once)
- Real-world examples (RabbitMQ, Kafka, SQS)
