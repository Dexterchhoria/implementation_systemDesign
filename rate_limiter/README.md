# Rate Limiter Implementation (Java)

## What is a Rate Limiter?

A rate limiter is a system design component that controls the rate at which users or services can access a resource. Think of it as a bouncer at a club - it decides who gets in and when, based on predefined rules.

**Why do we need it?**

- **Prevent resource exhaustion**: Stop a single user from overwhelming your servers
- **Cost control**: Limit API calls to third-party services (AWS, Stripe, etc.)
- **Fair usage**: Ensure all users get equal access to resources
- **Security**: Mitigate DDoS attacks and brute-force attempts
- **Quality of Service**: Maintain system stability under high load

**Real-world examples:**

- Twitter: 300 tweets per 3 hours per user
- GitHub API: 5,000 requests per hour per authenticated user
- Stripe API: 100 requests per second per account
- Login attempts: 5 failed attempts per 15 minutes

---

## Algorithm Deep Dive

### 1. Fixed Window Counter

**How it works:**

- Divide time into fixed windows (e.g., 0-60s, 60-120s, 120-180s)
- Count requests in the current window
- Reset counter when window expires

**Example:** Limit = 5 requests per minute

```
Window 1 (0-60s):   [R R R R R] ✓ (5 requests allowed)
Window 2 (60-120s): [R R R] ✓ (3 requests allowed)
```

**Pros:**

- Simple to implement
- Memory efficient (just store count + timestamp per user)
- Fast O(1) lookup

**Cons:**

- **Boundary burst problem**: At window edges, you can get 2x the limit
  ```
  Window 1: [_ _ _ _ _ R R R R R] (5 requests at 59s)
  Window 2: [R R R R R _ _ _ _ _] (5 requests at 61s)
  Result: 10 requests in 2 seconds! (should be max 5)
  ```

**When to use:** Simple use cases where approximate limiting is acceptable

---

### 2. Sliding Window Log

**How it works:**

- Store timestamp of every request in a log (queue/list)
- On new request, remove timestamps older than the window
- Count remaining timestamps and check against limit

**Example:** Limit = 3 requests per 10 seconds

```
Time: 0s  -> [0] (1 request, allowed)
Time: 3s  -> [0, 3] (2 requests, allowed)
Time: 7s  -> [0, 3, 7] (3 requests, allowed)
Time: 9s  -> [0, 3, 7] (still 3 in window, blocked)
Time: 11s -> [3, 7, 11] (0s expired, allowed)
```

**Pros:**

- **Most accurate** - no boundary issues
- Precise tracking of every request
- Fair distribution across time

**Cons:**

- **Memory intensive** - stores every request timestamp
- O(n) time complexity to clean old entries
- Not scalable for high-traffic users

**When to use:** When accuracy is critical and traffic is moderate (premium users, admin APIs)

---

### 3. Sliding Window Counter

**How it works:**

- Hybrid of Fixed Window and Sliding Log
- Keep counts for current and previous windows
- Use weighted calculation based on overlap

**Formula:**

```
Estimated count = (Previous window count × overlap%) + Current window count
```

**Example:** Limit = 10 requests per minute

```
Previous window (12:00-12:01): 8 requests
Current window (12:01-12:02):  3 requests
Current time: 12:01:30 (30 seconds into current window)

Overlap = 30s / 60s = 50%
Estimated = (8 × 0.5) + 3 = 7 requests
Decision: Allow (7 < 10)
```

**Pros:**

- Good balance of accuracy and efficiency
- Smooths out boundary issues
- Memory efficient (only 2 counters per user)

**Cons:**

- Approximation (not 100% accurate)
- Slightly more complex logic

**When to use:** Production systems needing good accuracy without memory overhead (recommended for most cases)

---

### 4. Token Bucket

**How it works:**

- Bucket holds tokens (capacity = max burst size)
- Tokens refill at constant rate
- Each request consumes 1 token
- Request allowed only if tokens available

**Example:** Capacity = 5, Refill = 2 tokens/second

```
t=0s:  [●●●●●] 5 tokens -> Request ✓ -> [●●●●] 4 tokens
t=0s:  [●●●●] 4 tokens -> Request ✓ -> [●●●] 3 tokens
t=0s:  [●●●] 3 tokens -> Request ✓ -> [●●] 2 tokens
t=0s:  [●●] 2 tokens -> Request ✓ -> [●] 1 token
t=0s:  [●] 1 token -> Request ✓ -> [] 0 tokens
t=0s:  [] 0 tokens -> Request ✗ BLOCKED

t=1s:  Refill 2 tokens -> [●●] 2 tokens
t=1s:  [●●] 2 tokens -> Request ✓ -> [●] 1 token
```

**Pros:**

- **Most flexible** - allows controlled bursts
- Smooth rate limiting over time
- Industry standard (AWS, Stripe, Shopify use this)
- Handles variable request sizes (can consume multiple tokens)

**Cons:**

- Slightly more complex than fixed window
- Requires floating-point math for refill calculation

**When to use:**

- Production APIs (most popular choice)
- When you want to allow bursts but maintain average rate
- When different operations have different costs

---

## What is Burst Handling?

**Burst** = A sudden spike of requests in a short time period.

Think of it like this:

- **Normal traffic**: User makes 1 request every 6 seconds (10 req/min average)
- **Burst traffic**: User makes 10 requests instantly, then nothing for 60 seconds (still 10 req/min average)

**Why bursts happen:**

- User refreshes page multiple times
- Mobile app reconnects and syncs data
- Batch operations (uploading multiple files)
- Retry logic after network failure
- Legitimate use cases (not attacks)

**Good burst handling** = Allow legitimate bursts while preventing abuse

**Example comparison:**

```
Scenario: Limit = 10 requests per minute

Fixed Window (Poor burst handling):
├─ 0-60s: [R R R R R R R R R R] ✓ All 10 allowed
├─ 61s:   [R] ✗ BLOCKED (new window, counter reset)
└─ Problem: Can't handle natural bursts across window boundaries

Token Bucket (Excellent burst handling):
├─ 0s:    [R R R R R R R R R R] ✓ All 10 allowed (bucket had 10 tokens)
├─ 6s:    [R] ✓ Allowed (1 token refilled)
├─ 12s:   [R] ✓ Allowed (1 more token refilled)
└─ Benefit: Allows initial burst, then smooth rate limiting
```

---

## Comparison Table

| Algorithm       | Accuracy | Memory | Complexity | Burst Handling         | Use Case                   |
| --------------- | -------- | ------ | ---------- | ---------------------- | -------------------------- |
| Fixed Window    | Low      | O(1)   | Simple     | Poor (boundary issue)  | Simple apps                |
| Sliding Log     | High     | O(n)   | Medium     | Excellent              | Low traffic, high accuracy |
| Sliding Counter | Medium   | O(1)   | Medium     | Good                   | Balanced production use    |
| Token Bucket    | High     | O(1)   | Medium     | Excellent (controlled) | **Most production APIs**   |

---

## Real-World Scenarios: Which Algorithm to Use?

### Scenario 1: E-commerce Login System

**Requirements:**

- Prevent brute-force attacks
- Limit: 5 login attempts per 15 minutes
- Must be strict (security critical)

**Best Choice: Sliding Window Log**

**Why?**

- Accuracy is critical for security
- Low traffic per user (few login attempts)
- Memory overhead acceptable (only stores 5 timestamps max)
- No boundary issues that attackers could exploit

```java
RateLimiter loginLimiter = new SlidingWindowLogLimiter(5, 15 * 60);
```

---

### Scenario 2: Public REST API (like Twitter API)

**Requirements:**

- 100 requests per minute per user
- Allow bursts (user might upload 10 photos at once)
- Millions of users
- Must be efficient

**Best Choice: Token Bucket**

**Why?**

- Allows legitimate bursts (10 photos uploaded instantly)
- Memory efficient O(1) per user
- Smooth rate limiting over time
- Industry standard (what Twitter actually uses)

```java
RateLimiter apiLimiter = new TokenBucketLimiter(100, 100.0 / 60);
```

---

### Scenario 3: Internal Microservice Communication

**Requirements:**

- Service A calls Service B
- Limit: 1000 requests per second
- High throughput
- Simplicity preferred

**Best Choice: Fixed Window Counter**

**Why?**

- Internal services (trusted, no malicious actors)
- Boundary issue less critical (not user-facing)
- Extremely fast O(1) with minimal overhead
- Easy to implement and debug

```java
RateLimiter serviceLimiter = new FixedWindowLimiter(1000, 1);
```

---

### Scenario 4: Payment Gateway API (like Stripe)

**Requirements:**

- 100 requests per second per merchant
- Must be fair and accurate
- Handle variable request costs (refund = 1 token, charge = 2 tokens)
- Prevent abuse

**Best Choice: Token Bucket (with weighted tokens)**

**Why?**

- Can assign different costs to different operations
- Allows controlled bursts (merchant processes batch payments)
- Accurate over time
- What Stripe actually uses

```java
TokenBucketLimiter paymentLimiter = new TokenBucketLimiter(100, 100);

// Different operations consume different tokens
if (operation.equals("charge")) {
    limiter.allowRequest(merchantId); // consumes 1 token
    limiter.allowRequest(merchantId); // consumes another (total 2)
} else if (operation.equals("refund")) {
    limiter.allowRequest(merchantId); // consumes 1 token
}
```

---

### Scenario 5: Video Streaming Service (like YouTube)

**Requirements:**

- Limit video uploads: 10 per day per user
- Long time window (24 hours)
- Memory efficiency critical (millions of users)

**Best Choice: Sliding Window Counter**

**Why?**

- Long time windows make Fixed Window boundary issue worse
- Sliding Log would store too many timestamps (memory expensive)
- Good accuracy without memory overhead
- Balances fairness and efficiency

```java
RateLimiter uploadLimiter = new SlidingWindowCounterLimiter(10, 24 * 60 * 60);
```

---

### Scenario 6: Rate Limiting by IP Address (DDoS Protection)

**Requirements:**

- 1000 requests per minute per IP
- Protect against DDoS
- Must handle millions of IPs
- Some IPs might be NAT gateways (shared by many users)

**Best Choice: Token Bucket**

**Why?**

- Allows bursts from legitimate NAT gateways
- Memory efficient (old IPs can be evicted)
- Smooth rate limiting prevents false positives
- Can combine with other strategies (blacklisting)

```java
RateLimiter ddosProtection = new TokenBucketLimiter(1000, 1000.0 / 60);
```

---

## Decision Tree: Which Algorithm Should I Use?

```
START
│
├─ Is accuracy critical? (security, payments)
│  └─ YES → Is traffic low-moderate?
│     ├─ YES → Use Sliding Window Log
│     └─ NO → Use Token Bucket
│
├─ Do you need to allow bursts?
│  └─ YES → Use Token Bucket
│
├─ Is this internal/trusted traffic?
│  └─ YES → Use Fixed Window Counter (simplest)
│
├─ Long time windows (hours/days)?
│  └─ YES → Use Sliding Window Counter
│
└─ Default choice for production APIs
   └─ Use Token Bucket (industry standard)
```

---

## Project Structure

```
rate_limiter/
├── src/
│   ├── RateLimiter.java (interface)
│   ├── FixedWindowLimiter.java
│   ├── SlidingWindowLogLimiter.java
│   ├── SlidingWindowCounterLimiter.java
│   ├── TokenBucketLimiter.java
│   └── RateLimiterDemo.java (examples)
└── README.md
```

---

## Usage

```java
// Token Bucket - Most common choice
RateLimiter limiter = new TokenBucketLimiter(10, 10.0 / 60); // 10 req/min

if (limiter.allowRequest("user_123")) {
    System.out.println("Request allowed");
} else {
    System.out.println("Rate limit exceeded");
}
```

---

## Compile and Run

```bash
cd rate_limiter/src
javac *.java
java RateLimiterDemo
```

---

## Interview Tips

**Common questions:**

1. "How would you handle distributed rate limiting?"

   - Use Redis with atomic operations (INCR, EXPIRE)
   - Centralized counter vs local counters with sync

2. "What if Redis goes down?"

   - Fallback to local rate limiting
   - Fail open (allow requests) vs fail closed (block requests)

3. "How do you handle clock skew in distributed systems?"

   - Use logical clocks or centralized time service
   - Token bucket is more resilient to clock issues

4. "Rate limit by what dimension?"
   - User ID, IP address, API key, endpoint, or combination

**Key concepts to mention:**

- Thread safety (ConcurrentHashMap, atomic operations)
- Time complexity and space complexity
- Trade-offs between accuracy and performance
- Real-world examples (AWS, Stripe, GitHub)
