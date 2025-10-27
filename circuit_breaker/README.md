# Circuit Breaker Implementation (Java)

## What is a Circuit Breaker?

A Circuit Breaker is a design pattern that prevents cascading failures in distributed systems by detecting failures and stopping requests to failing services. Think of it like an electrical circuit breaker in your home - when there's a problem, it trips to prevent damage.

**Key concept:** Fail fast instead of waiting for timeouts.

**Why do we need Circuit Breakers?**
- **Prevent cascading failures**: One failing service doesn't bring down entire system
- **Fast failure**: Return error immediately instead of waiting for timeout
- **Automatic recovery**: Test if service recovered and resume traffic
- **Resource protection**: Don't waste threads/connections on failing calls
- **System stability**: Maintain overall system health

**Real-world examples:**
- **Netflix Hystrix**: Circuit breaker library (now in maintenance mode)
- **Resilience4j**: Modern circuit breaker for Java
- **AWS Lambda**: Built-in circuit breaking
- **Istio**: Service mesh with circuit breaking
- **Spring Cloud Circuit Breaker**: Abstraction over multiple implementations

---

## The Three States

### 1. CLOSED (Normal Operation)

**Behavior:**
- All requests pass through
- Monitor for failures
- Count consecutive failures

**Transition:**
- If failures >= threshold → OPEN

```
Request → Circuit Breaker (CLOSED) → Service
          ↓ (success)
          Continue monitoring
```

---

### 2. OPEN (Failing)

**Behavior:**
- Reject all requests immediately
- Return error without calling service
- Wait for timeout period

**Transition:**
- After timeout → HALF_OPEN (test recovery)

```
Request → Circuit Breaker (OPEN) → ✗ Reject immediately
          ↓
          "Service unavailable"
```

**Benefits:**
- No wasted resources
- Fast failure (no timeout wait)
- Service gets time to recover

---

### 3. HALF_OPEN (Testing Recovery)

**Behavior:**
- Allow limited requests through
- Test if service recovered
- Monitor results carefully

**Transition:**
- If success → CLOSED (recovered)
- If failure → OPEN (still failing)

```
Request → Circuit Breaker (HALF_OPEN) → Service
          ↓ (success)
          CLOSED (recovered!)
          
          ↓ (failure)
          OPEN (still broken)
```

---

## State Transition Diagram

```
         ┌─────────┐
    ┌───→│ CLOSED  │←──────┐
    │    └─────────┘       │
    │         │             │
    │         │ failures    │ success
    │         │ >= threshold│
    │         ↓             │
    │    ┌─────────┐        │
    │    │  OPEN   │        │
    │    └─────────┘        │
    │         │             │
    │         │ timeout     │
    │         │ elapsed     │
    │         ↓             │
    │    ┌─────────┐        │
    └────│HALF_OPEN│────────┘
         └─────────┘
```

---

## Configuration Parameters

### 1. Failure Threshold
**What:** Number of consecutive failures before opening circuit

**Example:**
```java
failureThreshold = 5
// After 5 failures → OPEN
```

**Typical values:**
- Low latency services: 3-5 failures
- High latency services: 10-20 failures

---

### 2. Timeout
**What:** How long to wait before attempting recovery

**Example:**
```java
timeout = 30000 // 30 seconds
// Wait 30s before testing if service recovered
```

**Typical values:**
- Fast recovery services: 10-30 seconds
- Slow recovery services: 60-120 seconds

---

### 3. Success Threshold (HALF_OPEN)
**What:** Number of successful requests needed to close circuit

**Example:**
```java
successThreshold = 2
// Need 2 successful requests to close circuit
```

**Typical values:**
- Conservative: 3-5 successes
- Aggressive: 1-2 successes

---

## Real-World Scenarios

### Scenario 1: Microservices Communication

**Problem:**
- Service A calls Service B
- Service B is down (database issue)
- Service A waits 30s for timeout
- All threads blocked waiting
- Service A crashes (thread exhaustion)

**Without Circuit Breaker:**
```
Service A → Service B (down)
          ↓ wait 30s...
          ↓ wait 30s...
          ↓ wait 30s...
          ✗ All threads blocked
          ✗ Service A crashes
```

**With Circuit Breaker:**
```
Service A → Circuit Breaker → Service B (down)
          ↓ 5 failures
          Circuit OPEN
          
Service A → Circuit Breaker (OPEN)
          ↓ Fail fast (1ms)
          ✓ Service A stays healthy
```

**Benefits:**
- Service A doesn't crash
- Fast failure (1ms vs 30s)
- Service B gets time to recover

---

### Scenario 2: Payment Gateway Integration

**Problem:**
- E-commerce site calls payment gateway
- Gateway has intermittent issues
- Users wait 60s for timeout
- Poor user experience

**Solution: Circuit Breaker with Fallback**

```java
try {
    Payment result = circuitBreaker.execute(() -> 
        paymentGateway.charge(amount)
    );
    return result;
    
} catch (CircuitBreakerOpenException e) {
    // Fallback: Queue payment for later
    paymentQueue.add(payment);
    return "Payment queued, will process shortly";
}
```

**Benefits:**
- Users get immediate response
- Payments queued for retry
- System remains responsive

---

### Scenario 3: External API Calls

**Problem:**
- App calls weather API
- API rate limited (429 errors)
- App keeps retrying
- Wastes API quota

**Solution: Circuit Breaker**

```java
CircuitBreaker breaker = new CircuitBreaker(3, 60000, 30000);

try {
    Weather weather = breaker.execute(() -> 
        weatherAPI.getCurrentWeather(city)
    );
    
} catch (CircuitBreakerOpenException e) {
    // Use cached weather data
    return weatherCache.get(city);
}
```

**Benefits:**
- Stop hitting rate-limited API
- Use cached data
- Automatic retry after timeout

---

### Scenario 4: Database Connection Pool

**Problem:**
- Database overloaded
- All connections in use
- New requests wait indefinitely
- Application hangs

**Solution: Circuit Breaker on DB Calls**

```java
try {
    Data data = circuitBreaker.execute(() -> 
        database.query(sql)
    );
    
} catch (CircuitBreakerOpenException e) {
    // Return stale data from cache
    return cache.get(key);
}
```

**Benefits:**
- Protect database from overload
- Serve cached data
- Give database time to recover

---

## Advanced Patterns

### 1. Fallback Strategies

**Types of fallbacks:**

**a) Cached Data**
```java
try {
    return circuitBreaker.execute(() -> service.call());
} catch (Exception e) {
    return cache.get(key); // Stale but better than nothing
}
```

**b) Default Value**
```java
try {
    return circuitBreaker.execute(() -> service.call());
} catch (Exception e) {
    return defaultValue; // Safe default
}
```

**c) Degraded Functionality**
```java
try {
    return circuitBreaker.execute(() -> service.call());
} catch (Exception e) {
    return simplifiedResponse(); // Reduced features
}
```

**d) Queue for Later**
```java
try {
    return circuitBreaker.execute(() -> service.call());
} catch (Exception e) {
    queue.add(request); // Process later
    return "Queued for processing";
}
```

---

### 2. Bulkhead Pattern

**Concept:** Isolate resources to prevent total failure

**Example:**
```java
// Separate circuit breakers for different services
CircuitBreaker paymentBreaker = new CircuitBreaker(...);
CircuitBreaker inventoryBreaker = new CircuitBreaker(...);
CircuitBreaker shippingBreaker = new CircuitBreaker(...);

// If payment fails, inventory and shipping still work
```

---

### 3. Retry with Circuit Breaker

**Pattern:** Combine retry logic with circuit breaker

```java
int retries = 0;
while (retries < 3) {
    try {
        return circuitBreaker.execute(() -> service.call());
    } catch (CircuitBreakerOpenException e) {
        throw e; // Don't retry if circuit open
    } catch (Exception e) {
        retries++;
        Thread.sleep(1000 * retries); // Exponential backoff
    }
}
```

---

### 4. Metrics and Monitoring

**Key metrics to track:**

```java
- Request rate
- Success rate
- Failure rate
- Circuit state (CLOSED/OPEN/HALF_OPEN)
- Time in each state
- Rejected requests
```

**Alerting:**
```
Alert if:
- Circuit OPEN for > 5 minutes
- Success rate < 95%
- Rejected requests > 1000/min
```

---

## Configuration Best Practices

### 1. Failure Threshold

**Too low (e.g., 1):**
- Circuit opens on single failure
- Too sensitive
- Frequent false positives

**Too high (e.g., 100):**
- Takes too long to detect failure
- Wastes resources
- Defeats purpose

**Recommended:** 3-10 failures

---

### 2. Timeout

**Too short (e.g., 5s):**
- Circuit reopens before service recovers
- Constant state transitions
- Unstable

**Too long (e.g., 10min):**
- Service recovered but circuit still open
- Missed opportunities
- Poor user experience

**Recommended:** 30-60 seconds

---

### 3. Success Threshold (HALF_OPEN)

**Too low (e.g., 1):**
- Circuit closes on single success
- Might be false positive
- Premature closure

**Too high (e.g., 10):**
- Takes too long to close
- Delays recovery
- Unnecessary rejections

**Recommended:** 2-3 successes

---

## Common Pitfalls

### 1. No Fallback Strategy
```java
// BAD: Just throw exception
try {
    return circuitBreaker.execute(() -> service.call());
} catch (Exception e) {
    throw e; // User sees error
}

// GOOD: Provide fallback
try {
    return circuitBreaker.execute(() -> service.call());
} catch (Exception e) {
    return cache.get(key); // Graceful degradation
}
```

---

### 2. Shared Circuit Breaker
```java
// BAD: One circuit breaker for all services
CircuitBreaker breaker = new CircuitBreaker(...);
breaker.execute(() -> serviceA.call());
breaker.execute(() -> serviceB.call());
// If A fails, B is also blocked!

// GOOD: Separate circuit breakers
CircuitBreaker breakerA = new CircuitBreaker(...);
CircuitBreaker breakerB = new CircuitBreaker(...);
```

---

### 3. Ignoring Circuit State
```java
// BAD: Don't check state
service.call(); // Might hang

// GOOD: Use circuit breaker
circuitBreaker.execute(() -> service.call());
```

---

## Performance Impact

### Without Circuit Breaker
```
Request → Service (down)
        ↓ Wait 30s (timeout)
        ✗ Fail

Latency: 30,000ms
Threads: Blocked
```

### With Circuit Breaker
```
Request → Circuit Breaker (OPEN)
        ↓ Fail fast
        ✗ Reject

Latency: 1ms
Threads: Available
```

**Improvement:** 30,000x faster failure!

---

## Project Structure

```
circuit_breaker/
├── src/
│   ├── CircuitBreaker.java
│   ├── CircuitBreakerDemo.java
│   └── MockService.java
└── README.md
```

---

## Usage

```java
// Create circuit breaker
CircuitBreaker breaker = new CircuitBreaker(
    5,      // failure threshold
    30000,  // timeout (30s)
    10000   // retry timeout (10s)
);

// Execute with protection
try {
    String result = breaker.execute(() -> 
        externalService.call()
    );
    System.out.println("Success: " + result);
    
} catch (CircuitBreakerOpenException e) {
    // Circuit is open, use fallback
    System.out.println("Using cached data");
    return cache.get(key);
}
```

---

## Interview Tips

**Common questions:**

1. **"What is a Circuit Breaker?"**
   - Design pattern to prevent cascading failures
   - Three states: CLOSED, OPEN, HALF_OPEN
   - Fails fast instead of waiting for timeout

2. **"Why use Circuit Breaker?"**
   - Prevent cascading failures
   - Fast failure (1ms vs 30s timeout)
   - Automatic recovery testing
   - Resource protection

3. **"Explain the three states"**
   - CLOSED: Normal, monitor failures
   - OPEN: Reject requests, service failing
   - HALF_OPEN: Test if service recovered

4. **"What are the key parameters?"**
   - Failure threshold (3-10)
   - Timeout (30-60s)
   - Success threshold (2-3)

5. **"Circuit Breaker vs Retry?"**
   - Retry: Keep trying (might waste resources)
   - Circuit Breaker: Stop trying (protect system)
   - Use both: Retry with circuit breaker

6. **"What's a fallback strategy?"**
   - Cached data
   - Default value
   - Degraded functionality
   - Queue for later

**Key concepts to mention:**
- Three states (CLOSED, OPEN, HALF_OPEN)
- Fail fast principle
- Cascading failure prevention
- Automatic recovery
- Real-world examples (Netflix Hystrix, Resilience4j)
- Fallback strategies
