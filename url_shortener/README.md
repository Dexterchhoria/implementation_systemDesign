# URL Shortener Implementation (Java)

## What is a URL Shortener?

A URL shortener converts long URLs into short, memorable links. Think of it as a phone number speed dial - instead of remembering a long number, you press one button.

**Example:**
```
Long:  https://www.example.com/products/category/electronics/laptops?sort=price&filter=brand
Short: https://short.ly/abc123
```

**Why do we need URL shorteners?**
- **Readability**: Short links are easier to share and remember
- **Character limits**: Twitter (280 chars), SMS (160 chars)
- **Analytics**: Track clicks, geographic data, referrers
- **Branding**: Custom domains (bit.ly, goo.gl, t.co)
- **Link management**: Update destination without changing short URL
- **QR codes**: Shorter URLs = simpler QR codes

**Real-world examples:**
- **Bitly**: Most popular, 600M+ links created monthly
- **TinyURL**: One of the oldest (2002)
- **Twitter (t.co)**: Automatic shortening for all links
- **Google (goo.gl)**: Discontinued but was widely used
- **YouTube (youtu.be)**: Short links for videos

**Key metrics:**
- **Collision rate**: How often do we generate duplicate short codes?
- **Throughput**: URLs shortened per second
- **Latency**: Time to generate short URL
- **Storage**: Database size for billions of URLs

---

## Core Challenges

### 1. Unique Short Code Generation

**Problem:** Generate unique, short codes for billions of URLs

**Requirements:**
- Short (6-8 characters)
- Unique (no collisions)
- Random (not predictable)
- Fast (low latency)

**Solutions:**

#### A. Hash-Based Approach
```
Short code = hash(long_url).substring(0, 7)
```

**Pros:**
- Same URL always gets same short code (idempotent)
- Fast generation

**Cons:**
- Collision possible (birthday paradox)
- Need collision detection and retry
- Predictable (security concern)

#### B. Base62 Encoding (Auto-increment ID)
```
ID: 1 → Short: "b"
ID: 62 → Short: "10"
ID: 125 → Short: "1Z"
```

**Pros:**
- No collisions (unique IDs)
- Predictable length growth
- Simple implementation

**Cons:**
- Sequential (predictable, security issue)
- Requires centralized ID generator
- Can't generate offline

#### C. Random Generation + Collision Check
```
Short code = random(6 chars from [a-zA-Z0-9])
If exists in DB, retry
```

**Pros:**
- Truly random
- No central coordination
- Secure (unpredictable)

**Cons:**
- Collision probability increases with scale
- Requires DB lookup
- Retry overhead

#### D. Distributed ID Generator (Snowflake)
```
64-bit ID = timestamp + machine_id + sequence
Encode to Base62
```

**Pros:**
- Globally unique
- No coordination needed
- Time-ordered
- Scalable

**Cons:**
- Longer codes (11 chars for 64-bit)
- Clock synchronization needed

---

## Base62 Encoding Explained

**Why Base62?**
- Uses: a-z (26) + A-Z (26) + 0-9 (10) = 62 characters
- URL-safe (no special characters)
- Case-sensitive (more combinations)

**Math:**
```
6 characters = 62^6 = 56.8 billion combinations
7 characters = 62^7 = 3.5 trillion combinations
8 characters = 62^8 = 218 trillion combinations
```

**Example conversion:**
```
Decimal: 125
125 ÷ 62 = 2 remainder 1
2 ÷ 62 = 0 remainder 2

Read remainders bottom-up: 2, 1
Base62: "21" → "2b" (using charset)
```

**Charset:**
```
0-9  → 0-9
10-35 → a-z
36-61 → A-Z
```

---

## System Design Considerations

### 1. Read vs Write Ratio

**Typical ratio: 100:1 (read-heavy)**
- Most URLs are clicked many times
- Few URLs are created
- Optimize for read performance (caching)

### 2. Storage Estimation

**Assumptions:**
- 100M new URLs per day
- Each URL: 500 bytes (long URL + metadata)
- Retention: 10 years

**Calculation:**
```
Daily: 100M × 500 bytes = 50 GB
Yearly: 50 GB × 365 = 18.25 TB
10 years: 18.25 TB × 10 = 182.5 TB
```

### 3. Bandwidth Estimation

**Assumptions:**
- 100M writes/day
- 10B reads/day (100:1 ratio)

**Calculation:**
```
Write: 100M × 500 bytes / 86400 sec = 578 KB/s
Read: 10B × 500 bytes / 86400 sec = 57.8 MB/s
```

### 4. Cache Strategy

**What to cache:**
- Hot URLs (20% of URLs get 80% of traffic)
- Cache size: 20% of daily URLs
- Cache hit rate: 80%+

**Cache policy:**
- LRU eviction
- TTL: 24 hours
- Distributed cache (Redis)

---

## Database Schema

### Option 1: Simple Schema
```sql
CREATE TABLE urls (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    short_code VARCHAR(10) UNIQUE NOT NULL,
    long_url TEXT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP,
    INDEX idx_short_code (short_code)
);
```

### Option 2: With Analytics
```sql
CREATE TABLE urls (
    id BIGINT PRIMARY KEY,
    short_code VARCHAR(10) UNIQUE NOT NULL,
    long_url TEXT NOT NULL,
    user_id BIGINT,
    created_at TIMESTAMP,
    expires_at TIMESTAMP,
    click_count INT DEFAULT 0,
    INDEX idx_short_code (short_code),
    INDEX idx_user_id (user_id)
);

CREATE TABLE clicks (
    id BIGINT PRIMARY KEY,
    short_code VARCHAR(10),
    clicked_at TIMESTAMP,
    ip_address VARCHAR(45),
    user_agent TEXT,
    referrer TEXT,
    country VARCHAR(2),
    INDEX idx_short_code (short_code),
    INDEX idx_clicked_at (clicked_at)
);
```

---

## API Design

### 1. Shorten URL
```
POST /api/shorten
Request:
{
    "long_url": "https://example.com/very/long/url",
    "custom_alias": "mylink",  // optional
    "expires_at": "2025-12-31"  // optional
}

Response:
{
    "short_url": "https://short.ly/abc123",
    "short_code": "abc123",
    "long_url": "https://example.com/very/long/url",
    "created_at": "2024-10-26T10:00:00Z"
}
```

### 2. Redirect
```
GET /{short_code}
Response: 302 Redirect to long_url
```

### 3. Get Analytics
```
GET /api/analytics/{short_code}
Response:
{
    "short_code": "abc123",
    "long_url": "https://example.com/...",
    "total_clicks": 1523,
    "clicks_by_date": {...},
    "clicks_by_country": {...}
}
```

---

## Algorithms Comparison

| Approach | Uniqueness | Length | Scalability | Complexity |
|----------|------------|--------|-------------|------------|
| Hash (MD5) | Collision possible | 7 chars | High | Low |
| Auto-increment + Base62 | Guaranteed | 6-7 chars | Medium | Low |
| Random + Check | High probability | 6-7 chars | High | Medium |
| Snowflake + Base62 | Guaranteed | 11 chars | Very High | High |

---

## Real-World Scenarios

### Scenario 1: Twitter-like Service
**Requirements:**
- Billions of tweets with links
- High read traffic
- Short codes (character limit)
- Fast redirects

**Best Choice: Auto-increment + Base62 + Cache**

**Why?**
- Simple and fast
- Predictable length (6-7 chars)
- Cache hot links (celebrities, viral tweets)
- Sequential IDs help with sharding

---

### Scenario 2: Marketing Campaign Tool
**Requirements:**
- Custom aliases (brand.ly/summer-sale)
- Analytics (clicks, geography, devices)
- Link expiration
- Low volume

**Best Choice: Random + Collision Check**

**Why?**
- Custom aliases supported
- Security (unpredictable)
- Analytics-friendly
- Volume manageable

---

### Scenario 3: Enterprise Link Management
**Requirements:**
- Multi-tenant (many companies)
- Custom domains (company.short/link)
- High security
- Audit logs

**Best Choice: Snowflake ID + Base62**

**Why?**
- Globally unique across tenants
- No coordination needed
- Time-ordered (audit trail)
- Scalable

---

## Advanced Topics

### 1. Rate Limiting
Prevent abuse (spam, DDoS):
- 10 URLs per hour per IP
- 100 URLs per day per user
- Use Token Bucket algorithm

### 2. Custom Aliases
```
POST /api/shorten
{
    "long_url": "...",
    "custom_alias": "summer-sale"
}

Result: https://short.ly/summer-sale
```

**Challenges:**
- Check availability
- Prevent profanity
- Reserve system aliases (admin, api, etc.)

### 3. Link Expiration
```sql
-- Cleanup job runs daily
DELETE FROM urls WHERE expires_at < NOW();
```

### 4. Security
- **Malicious URLs**: Scan for phishing, malware
- **Rate limiting**: Prevent spam
- **CAPTCHA**: For anonymous users
- **Blacklist**: Block known bad domains

### 5. Analytics
- **Real-time**: Redis counters
- **Historical**: Batch process to data warehouse
- **Metrics**: Clicks, geography, devices, referrers

### 6. High Availability
- **Database replication**: Master-slave
- **Caching**: Redis cluster
- **CDN**: Cache redirects at edge
- **Load balancing**: Multiple app servers

---

## Scaling Strategies

### 1. Database Sharding
```
Shard key = hash(short_code) % num_shards
Shard 1: a-m
Shard 2: n-z
```

### 2. Caching Layer
```
Cache: Redis (hot URLs)
DB: PostgreSQL (all URLs)
Hit rate: 80%+
```

### 3. CDN for Redirects
```
Edge location caches redirect
Reduces latency from 100ms to 10ms
```

### 4. Asynchronous Analytics
```
Click event → Kafka → Analytics pipeline
Don't block redirect on analytics write
```

---

## Project Structure

```
url_shortener/
├── src/
│   ├── URLShortener.java (interface)
│   ├── Base62Encoder.java
│   ├── HashBasedShortener.java
│   ├── RandomShortener.java
│   ├── SnowflakeShortener.java
│   ├── URLRepository.java
│   └── URLShortenerDemo.java
└── README.md
```

---

## Usage

```java
// Base62 with auto-increment
URLShortener shortener = new Base62Shortener();

String shortCode = shortener.shorten("https://example.com/very/long/url");
// Result: "abc123"

String longUrl = shortener.expand(shortCode);
// Result: "https://example.com/very/long/url"
```

---

## Interview Tips

**Common questions:**

1. **"How do you generate unique short codes?"**
   - Base62 encoding of auto-increment ID (simple)
   - Random generation with collision check (secure)
   - Snowflake ID for distributed systems (scalable)

2. **"How do you handle collisions?"**
   - Auto-increment: No collisions
   - Hash: Retry with salt
   - Random: Check DB and retry

3. **"How many URLs can you store with 6 characters?"**
   - 62^6 = 56.8 billion
   - 7 chars = 3.5 trillion

4. **"How do you scale reads?"**
   - Cache hot URLs (Redis)
   - CDN for redirects
   - Database read replicas

5. **"How do you prevent abuse?"**
   - Rate limiting (per IP, per user)
   - CAPTCHA for anonymous users
   - URL scanning (malware, phishing)

6. **"What if the database goes down?"**
   - Read: Serve from cache (degraded mode)
   - Write: Queue requests, process when DB recovers

**Key concepts to mention:**
- Base62 encoding
- Read-heavy workload (100:1 ratio)
- Caching strategy (80% hit rate)
- Database sharding for scale
- Analytics pipeline (async)
- Security (rate limiting, URL scanning)
