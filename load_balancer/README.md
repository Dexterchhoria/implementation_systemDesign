# Load Balancer Implementation (Java)

## What is a Load Balancer?

A load balancer is a system that distributes incoming network traffic across multiple servers to ensure no single server bears too much load. Think of it as a traffic cop directing cars to different lanes to prevent congestion.

**Why do we need load balancing?**
- **High availability**: If one server fails, traffic routes to healthy servers
- **Scalability**: Add more servers to handle increased traffic
- **Performance**: Distribute load evenly to prevent bottlenecks
- **Maintenance**: Take servers offline without downtime
- **Geographic distribution**: Route users to nearest server

**Real-world examples:**
- **AWS ELB**: Elastic Load Balancer distributes traffic across EC2 instances
- **NGINX**: Popular reverse proxy and load balancer
- **HAProxy**: High-performance TCP/HTTP load balancer
- **Google Cloud Load Balancer**: Global load balancing
- **Cloudflare**: CDN with built-in load balancing

**Key metrics:**
- **Throughput**: Requests per second handled
- **Latency**: Response time
- **Server utilization**: CPU/memory usage per server
- **Health check**: Monitor server availability

---

## Load Balancing Algorithms

### 1. Round Robin

**Strategy**: Distribute requests sequentially to each server in rotation.

**How it works:**
- Maintain a list of servers
- Send request to next server in sequence
- Loop back to first server after reaching the end

**Example:**
```
Servers: [S1, S2, S3]

Request 1 → S1
Request 2 → S2
Request 3 → S3
Request 4 → S1 (loop back)
Request 5 → S2
Request 6 → S3
```

**Pros:**
- Simple to implement
- Fair distribution (each server gets equal requests)
- No state tracking needed
- Works well when servers have equal capacity

**Cons:**
- Ignores server load/capacity
- Doesn't consider request complexity
- Can overload slower servers
- No session persistence

**When to use:** 
- Servers have similar specs
- Requests have similar processing time
- Simple setup, internal services

---

### 2. Weighted Round Robin

**Strategy**: Assign weights to servers based on capacity, send more requests to powerful servers.

**How it works:**
- Each server has a weight (e.g., S1=3, S2=2, S3=1)
- Distribute requests proportionally to weights
- Higher weight = more requests

**Example:**
```
Servers: [S1(weight=3), S2(weight=2), S3(weight=1)]

Request 1 → S1
Request 2 → S1
Request 3 → S1 (S1 gets 3 requests)
Request 4 → S2
Request 5 → S2 (S2 gets 2 requests)
Request 6 → S3 (S3 gets 1 request)
Request 7 → S1 (repeat cycle)
```

**Pros:**
- Handles heterogeneous servers (different capacities)
- Better resource utilization
- Flexible configuration

**Cons:**
- Still ignores real-time load
- Requires manual weight configuration
- Doesn't adapt to changing conditions

**When to use:**
- Servers have different specs (8-core vs 4-core)
- Known capacity differences
- Static workloads

---

### 3. Least Connections

**Strategy**: Send request to server with fewest active connections.

**How it works:**
- Track active connections per server
- Select server with minimum connections
- Increment connection count on assignment
- Decrement when connection closes

**Example:**
```
Servers: [S1(2 conn), S2(5 conn), S3(3 conn)]

New request → S1 (has least connections: 2)
S1 now has 3 connections

Servers: [S1(3 conn), S2(5 conn), S3(3 conn)]
New request → S1 or S3 (tie, pick first)
```

**Pros:**
- Considers real-time server load
- Better for long-lived connections (WebSockets, databases)
- Adapts to varying request durations
- More balanced than Round Robin

**Cons:**
- Requires connection tracking (state)
- Slightly more complex
- Doesn't consider server capacity
- Connection count ≠ actual load

**When to use:**
- Long-lived connections (WebSockets, streaming)
- Requests have varying processing times
- Database connection pools

---

### 4. Weighted Least Connections

**Strategy**: Combine Least Connections with server weights.

**Formula:**
```
Score = Active Connections / Weight
Select server with lowest score
```

**Example:**
```
Servers: [S1(4 conn, weight=2), S2(3 conn, weight=1), S3(2 conn, weight=1)]

S1 score = 4/2 = 2.0
S2 score = 3/1 = 3.0
S3 score = 2/1 = 2.0

New request → S1 or S3 (lowest score: 2.0)
```

**Pros:**
- Best of both worlds (capacity + load)
- Most balanced distribution
- Adapts to real-time conditions

**Cons:**
- Most complex to implement
- Requires both weight config and connection tracking

**When to use:** Production systems with heterogeneous servers and varying loads

---

### 5. IP Hash (Consistent Hashing)

**Strategy**: Hash client IP to determine server, ensures same client always goes to same server.

**How it works:**
- Hash client IP address
- Map hash to server using modulo or consistent hashing
- Same IP always routes to same server

**Example:**
```
Servers: [S1, S2, S3]

Client IP: 192.168.1.10
Hash: hash("192.168.1.10") = 12345
Server: 12345 % 3 = 0 → S1

Client IP: 192.168.1.20
Hash: hash("192.168.1.20") = 67890
Server: 67890 % 3 = 0 → S1

Same client always → S1
```

**Pros:**
- Session persistence (sticky sessions)
- No session storage needed
- Good for stateful applications
- Cache locality (same user hits same cache)

**Cons:**
- Uneven distribution if IPs not random
- Adding/removing servers disrupts mappings
- NAT/proxy can cause many users to same server

**When to use:**
- Stateful applications (shopping carts, user sessions)
- Cache optimization
- WebSocket connections

---

### 6. Least Response Time

**Strategy**: Send request to server with lowest average response time.

**How it works:**
- Track response time for each server
- Calculate moving average
- Select server with best performance

**Pros:**
- Performance-aware
- Adapts to server health
- Best user experience

**Cons:**
- Complex to implement
- Requires response time tracking
- Can create feedback loops

**When to use:** When response time is critical (real-time APIs, gaming)

---

## Comparison Table

| Algorithm | Complexity | State Required | Distribution | Session Persistence | Best For |
|-----------|------------|----------------|--------------|---------------------|----------|
| Round Robin | Low | None | Even | No | Simple, equal servers |
| Weighted RR | Low | None | Proportional | No | Different server specs |
| Least Connections | Medium | Connection count | Dynamic | No | Long-lived connections |
| Weighted LC | High | Connections + weights | Dynamic | No | **Production (best balance)** |
| IP Hash | Medium | None | Variable | Yes | Stateful apps |
| Least Response Time | High | Response metrics | Dynamic | No | Performance-critical |

---

## Health Checks

Load balancers must detect unhealthy servers and stop routing traffic to them.

**Types of health checks:**

1. **Passive**: Monitor actual request failures
   - Mark server unhealthy after N consecutive failures
   - Simple but reactive

2. **Active**: Periodically ping servers
   - HTTP health endpoint (GET /health)
   - TCP connection test
   - Custom health check logic

**Example health check:**
```java
// Every 10 seconds, check if server responds
if (server.ping()) {
    server.markHealthy();
} else {
    failureCount++;
    if (failureCount >= 3) {
        server.markUnhealthy();
    }
}
```

---

## Real-World Scenarios

### Scenario 1: E-commerce Website
**Requirements:**
- Handle Black Friday traffic spikes
- Shopping cart must persist
- 10 servers (5 powerful, 5 standard)

**Best Choice: IP Hash + Weighted Round Robin**

**Why?**
- IP Hash for session persistence (shopping cart)
- Weighted for different server capacities
- Fallback to other servers if primary fails

---

### Scenario 2: Microservices API Gateway
**Requirements:**
- 100+ backend services
- Requests vary in complexity
- Servers have equal specs

**Best Choice: Least Connections**

**Why?**
- Handles varying request durations
- Simple (no weights needed)
- Adapts to real-time load

---

### Scenario 3: WebSocket Chat Application
**Requirements:**
- Long-lived connections
- Users must stay on same server
- 20 servers with different capacities

**Best Choice: IP Hash + Weighted Least Connections**

**Why?**
- IP Hash for connection persistence
- Weighted LC for capacity differences
- Tracks long-lived connections

---

### Scenario 4: Video Streaming CDN
**Requirements:**
- Global users
- Route to nearest server
- Cache optimization

**Best Choice: Geographic + IP Hash**

**Why?**
- Geographic routing for latency
- IP Hash for cache locality
- Same user hits same cache

---

### Scenario 5: Database Connection Pool
**Requirements:**
- 3 database replicas
- Read-heavy workload
- Minimize connection overhead

**Best Choice: Least Connections**

**Why?**
- Prevents connection exhaustion
- Balances read load
- Simple and effective

---

## Advanced Topics

### 1. Layer 4 vs Layer 7 Load Balancing

**Layer 4 (Transport Layer):**
- Routes based on IP/Port
- Faster (no packet inspection)
- Protocol-agnostic
- Example: TCP load balancing

**Layer 7 (Application Layer):**
- Routes based on HTTP headers, URL, cookies
- Slower (inspects packet content)
- More flexible (route /api to API servers, /static to CDN)
- Example: NGINX, HAProxy

### 2. Consistent Hashing

Solves the problem of adding/removing servers in IP Hash.

**Traditional Hash:**
```
Server = hash(IP) % N
Problem: Adding server changes N, remaps all keys
```

**Consistent Hashing:**
```
- Place servers on a ring (0-360°)
- Hash IP to angle on ring
- Route to next server clockwise
- Adding server only affects adjacent keys
```

### 3. Circuit Breaker Pattern

Prevent cascading failures when servers are down.

**States:**
- **Closed**: Normal operation
- **Open**: Too many failures, stop sending requests
- **Half-Open**: Test if server recovered

---

## Project Structure

```
load_balancer/
├── src/
│   ├── LoadBalancer.java (interface)
│   ├── Server.java
│   ├── RoundRobinLB.java
│   ├── WeightedRoundRobinLB.java
│   ├── LeastConnectionsLB.java
│   ├── IPHashLB.java
│   └── LoadBalancerDemo.java
└── README.md
```

---

## Usage

```java
// Create servers
List<Server> servers = Arrays.asList(
    new Server("Server-1", "192.168.1.1", 8080),
    new Server("Server-2", "192.168.1.2", 8080),
    new Server("Server-3", "192.168.1.3", 8080)
);

// Round Robin
LoadBalancer lb = new RoundRobinLB(servers);
Server server = lb.getNextServer("client-ip");
```

---

## Interview Tips

**Common questions:**

1. **"How do you handle server failures?"**
   - Health checks (active/passive)
   - Circuit breaker pattern
   - Automatic retry with exponential backoff
   - Remove unhealthy servers from pool

2. **"What's the difference between Round Robin and Least Connections?"**
   - RR: Sequential, ignores load
   - LC: Dynamic, considers active connections
   - LC better for varying request durations

3. **"How do you implement session persistence?"**
   - IP Hash (hash client IP to server)
   - Sticky sessions (cookie-based)
   - Shared session store (Redis)

4. **"How would you scale a load balancer?"**
   - Multiple load balancers (DNS round robin)
   - Hardware load balancers (F5, Citrix)
   - Cloud load balancers (AWS ELB, GCP LB)
   - Anycast routing

**Key concepts to mention:**
- Health checks and failover
- Session persistence vs stateless
- Layer 4 vs Layer 7
- Consistent hashing for distributed systems
- Trade-offs between algorithms
