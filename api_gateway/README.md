# API Gateway Implementation (Java)

## What is an API Gateway?

An API Gateway is a single entry point for all client requests to backend microservices. Think of it as a receptionist in a building - you tell them what you need, and they direct you to the right department.

**Key concept:** Single entry point that routes, transforms, and manages API requests.

**Why do we need an API Gateway?**
- **Single entry point**: Clients don't need to know about multiple services
- **Routing**: Direct requests to appropriate microservices
- **Authentication**: Centralized security (JWT, OAuth)
- **Rate limiting**: Prevent abuse
- **Load balancing**: Distribute traffic
- **Request/Response transformation**: Adapt protocols, formats
- **Caching**: Reduce backend load
- **Monitoring**: Centralized logging, metrics

**Real-world examples:**
- **AWS API Gateway**: Managed API gateway service
- **Kong**: Open-source API gateway
- **NGINX**: Reverse proxy and API gateway
- **Zuul**: Netflix's API gateway (now deprecated)
- **Spring Cloud Gateway**: Java-based gateway

**Common use cases:**
- Microservices architecture
- Mobile/Web API backends
- Third-party API management
- Legacy system modernization

---

## Core Responsibilities

### 1. Request Routing
Route requests to appropriate backend services based on path, headers, or other criteria.

**Example:**
```
/api/users/*     → User Service
/api/orders/*    → Order Service
/api/products/*  → Product Service
```

### 2. Authentication & Authorization
Verify user identity and permissions before forwarding requests.

**Flow:**
```
Client → API Gateway (check JWT) → Backend Service
         ↓ (if invalid)
         401 Unauthorized
```

### 3. Rate Limiting
Prevent abuse by limiting requests per user/IP.

**Example:**
```
Free tier:  100 requests/hour
Pro tier:   1000 requests/hour
Enterprise: Unlimited
```

### 4. Request/Response Transformation
Modify requests/responses (headers, body, format).

**Example:**
```
Client sends: XML
Gateway transforms to: JSON
Backend receives: JSON
```

### 5. Load Balancing
Distribute requests across multiple instances.

**Example:**
```
/api/users → [User Service 1, User Service 2, User Service 3]
```

### 6. Caching
Cache responses to reduce backend load.

**Example:**
```
GET /api/products/123
→ Check cache
→ If hit: Return cached response
→ If miss: Forward to backend, cache response
```

### 7. Circuit Breaking
Prevent cascading failures when backend services are down.

**States:**
- **Closed**: Normal operation
- **Open**: Too many failures, reject requests
- **Half-Open**: Test if service recovered

---

## Architecture Patterns

### 1. Simple Gateway (Single Entry Point)
```
Client → API Gateway → Backend Services
```

**Pros:**
- Simple
- Single point of control

**Cons:**
- Single point of failure
- Bottleneck

### 2. Gateway with Service Discovery
```
Client → API Gateway → Service Registry → Backend Services
```

**Pros:**
- Dynamic service discovery
- Auto-scaling friendly

**Cons:**
- More complex
- Requires service registry (Consul, Eureka)

### 3. Backend for Frontend (BFF)
```
Web Client → Web Gateway → Backend Services
Mobile Client → Mobile Gateway → Backend Services
```

**Pros:**
- Optimized for each client type
- Different rate limits, caching strategies

**Cons:**
- More gateways to maintain
- Code duplication

---

## Key Features Implementation

### 1. Request Routing

**Path-based routing:**
```java
if (path.startsWith("/api/users")) {
    return userService.handle(request);
} else if (path.startsWith("/api/orders")) {
    return orderService.handle(request);
}
```

**Header-based routing:**
```java
String version = request.getHeader("API-Version");
if (version.equals("v2")) {
    return serviceV2.handle(request);
} else {
    return serviceV1.handle(request);
}
```

### 2. Authentication

**JWT validation:**
```java
String token = request.getHeader("Authorization");
if (jwtValidator.isValid(token)) {
    // Forward to backend
} else {
    return Response.status(401).build();
}
```

### 3. Rate Limiting

**Token bucket:**
```java
String userId = extractUserId(request);
if (rateLimiter.allowRequest(userId)) {
    // Forward to backend
} else {
    return Response.status(429).build(); // Too Many Requests
}
```

### 4. Circuit Breaker

**Hystrix pattern:**
```java
try {
    return backendService.call();
} catch (Exception e) {
    circuitBreaker.recordFailure();
    if (circuitBreaker.isOpen()) {
        return fallbackResponse();
    }
    throw e;
}
```

---

## Real-World Scenarios

### Scenario 1: E-commerce Platform

**Requirements:**
- 10 microservices (users, products, orders, payments, etc.)
- Mobile app, web app, admin panel
- Different rate limits per client type
- Centralized authentication

**Solution: API Gateway with BFF**

**Architecture:**
```
Mobile App → Mobile Gateway → Microservices
Web App → Web Gateway → Microservices
Admin Panel → Admin Gateway → Microservices
```

**Benefits:**
- Optimized responses for each client
- Different caching strategies
- Separate rate limits

---

### Scenario 2: Legacy System Modernization

**Requirements:**
- Old monolith (SOAP/XML)
- New microservices (REST/JSON)
- Gradual migration
- Clients shouldn't notice changes

**Solution: API Gateway with Protocol Translation**

**Flow:**
```
Client (REST/JSON) → API Gateway → Transform → Legacy (SOAP/XML)
                                  → Route → New Services (REST/JSON)
```

**Benefits:**
- Transparent migration
- Protocol translation
- Gradual service replacement

---

### Scenario 3: Multi-Tenant SaaS

**Requirements:**
- 1000+ tenants
- Tenant isolation
- Different rate limits per tenant
- Usage tracking

**Solution: API Gateway with Tenant Routing**

**Flow:**
```
Request with tenant ID → API Gateway
                       → Check tenant limits
                       → Route to tenant's shard
                       → Track usage
```

**Benefits:**
- Tenant isolation
- Per-tenant rate limiting
- Usage-based billing

---

## Performance Considerations

### 1. Latency
**Problem:** Gateway adds latency

**Solutions:**
- Keep gateway logic minimal
- Use async/non-blocking I/O
- Cache aggressively
- Connection pooling

**Typical latency:**
- Simple routing: 1-5ms
- With auth: 5-10ms
- With transformation: 10-20ms

### 2. Throughput
**Problem:** Gateway becomes bottleneck

**Solutions:**
- Horizontal scaling (multiple gateway instances)
- Load balancer in front of gateways
- Optimize hot paths

**Typical throughput:**
- Single instance: 10,000-50,000 req/s
- Clustered: 100,000+ req/s

### 3. Availability
**Problem:** Gateway is single point of failure

**Solutions:**
- Multiple gateway instances
- Health checks
- Auto-scaling
- Circuit breakers

**Target availability:**
- 99.9% (8.76 hours downtime/year)
- 99.99% (52.56 minutes downtime/year)

---

## Security Best Practices

### 1. Authentication
- JWT tokens (stateless)
- OAuth 2.0 (delegated authorization)
- API keys (for service-to-service)

### 2. Authorization
- Role-based access control (RBAC)
- Attribute-based access control (ABAC)
- Scope-based permissions

### 3. Input Validation
- Validate all inputs
- Sanitize data
- Prevent injection attacks

### 4. Rate Limiting
- Per user/IP/API key
- Different limits per endpoint
- Burst protection

### 5. HTTPS Only
- TLS 1.2+
- Certificate validation
- HSTS headers

---

## Monitoring & Observability

### 1. Metrics
- Request rate (req/s)
- Latency (p50, p95, p99)
- Error rate (4xx, 5xx)
- Backend service health

### 2. Logging
- Request/response logs
- Error logs
- Audit logs (authentication, authorization)

### 3. Tracing
- Distributed tracing (Jaeger, Zipkin)
- Request ID propagation
- Service dependency mapping

---

## Common Pitfalls

### 1. Too Much Logic in Gateway
```java
// BAD: Business logic in gateway
if (order.total > 1000) {
    applyDiscount(order);
}
```

**Solution:** Keep gateway thin, push logic to services

### 2. Synchronous Calls
```java
// BAD: Blocking calls
Response r1 = service1.call(); // Wait
Response r2 = service2.call(); // Wait
```

**Solution:** Use async/parallel calls

### 3. No Circuit Breaker
```java
// BAD: No protection
return backendService.call(); // Hangs if service down
```

**Solution:** Implement circuit breaker

---

## Project Structure

```
api_gateway/
├── src/
│   ├── APIGateway.java
│   ├── Router.java
│   ├── AuthFilter.java
│   ├── RateLimitFilter.java
│   ├── CircuitBreaker.java
│   └── APIGatewayDemo.java
└── README.md
```

---

## Interview Tips

**Common questions:**

1. **"What is an API Gateway?"**
   - Single entry point for microservices
   - Handles routing, auth, rate limiting
   - Simplifies client-side logic

2. **"What are the main responsibilities?"**
   - Routing
   - Authentication/Authorization
   - Rate limiting
   - Load balancing
   - Caching
   - Monitoring

3. **"How do you handle failures?"**
   - Circuit breaker pattern
   - Fallback responses
   - Retry with exponential backoff
   - Health checks

4. **"What's the difference between API Gateway and Load Balancer?"**
   - Load Balancer: Distributes traffic (Layer 4/7)
   - API Gateway: Routing + Auth + Rate limiting + More (Layer 7)
   - Gateway often includes load balancing

5. **"How do you scale an API Gateway?"**
   - Horizontal scaling (multiple instances)
   - Stateless design
   - Load balancer in front
   - Caching

6. **"What are alternatives to API Gateway?"**
   - Service mesh (Istio, Linkerd)
   - Direct service-to-service calls
   - Client-side load balancing

**Key concepts to mention:**
- Single entry point
- Microservices pattern
- Circuit breaker
- Rate limiting
- Authentication/Authorization
- Real-world examples (Kong, AWS API Gateway)
