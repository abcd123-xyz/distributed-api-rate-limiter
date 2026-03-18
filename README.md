# 🚀 Distributed API Rate Limiter (Spring Boot)

A production-oriented **Spring Boot backend system** implementing a **Sliding Window Rate Limiting algorithm** to control API traffic per user.

This project demonstrates **backend engineering, system design, and DSA integration**, designed to simulate real-world scenarios such as **API throttling in banking systems, login protection, and traffic control**.

---

## 📌 Overview

Modern backend systems must prevent overload and ensure fair usage.
This project enforces **per-user request limits** within a defined time window.

* Limits API calls per userId
* Uses **Sliding Window algorithm** for accuracy
* Supports both **in-memory and Redis-based distributed setups**

---

## 🛠️ Tech Stack

* **Java + Spring Boot**
* **Maven (Maven Wrapper: mvnw.cmd)**
* **REST APIs**
* **In-memory storage (HashMap + timestamps)**
* *(Optional)* Redis for distributed rate limiting
* Spring Boot Actuator + Micrometer (metrics)

---

## 🧱 System Architecture

```text
Client (Postman / API Consumer)
        ↓
Controller (API Layer)
        ↓
Service (Business Logic - Rate Limiting)
        ↓
Repository (Data Access Layer)
        ↓
In-Memory Store / Redis
```

### Design Principles:

* **Separation of Concerns** (Controller → Service → Repository)
* **Scalability** (Switch between in-memory and Redis)
* **Extensibility** (Pluggable storage layer)

---

## 🔄 Request Flow

1. Client sends request with `userId`
2. Controller receives request and forwards to Service
3. Service:

   * Fetches timestamps from repository
   * Removes expired timestamps (`now - window`)
   * Checks if request count < limit
4. If allowed:

   * Adds current timestamp
   * Returns success response
5. If limit exceeded:

   * Returns **HTTP 429 (Too Many Requests)**

---

## ⚙️ Core Features

* Sliding Window rate limiting per user
* Thread-safe request handling
* Configurable limits via properties
* HTTP-compliant responses
* Modular and scalable design

---

## 📊 Rate Limiting Logic

* Each user maintains a list of request timestamps
* On each request:

  * Remove expired timestamps
  * Check active request count
  * Allow or reject

Implementation uses:

```java
HashMap<Long, List<Long>>
```

---

## 🌐 API Endpoints

### 🔹 Access Resource

`GET /api/resource?userId={id}`

* **200 OK** → Request allowed
* **429 Too Many Requests** → Limit exceeded

---

### 🔹 Check Status

`GET /api/status?userId={id}`

Returns:

* Current request count
* Rate limit metadata

---

## 📩 Response Headers

* `X-RateLimit-Limit` → Max allowed requests
* `X-RateLimit-Remaining` → Remaining requests
* `X-RateLimit-Reset` → Reset time (epoch seconds)
* `Retry-After` → Time until next request allowed (on 429)

---

## ⚙️ Configuration

Edit `application.properties`:

```properties
rate.limit=5
rate.window=60000
rate.backend=inmemory
```

### Redis Configuration (Optional)

```properties
spring.data.redis.host=localhost
spring.data.redis.port=6379
```

---

## 📂 Project Structure

```
controller/
    RateLimiterController.java

service/
    RateLimiterService.java

repository/
    InMemoryStore.java
    RedisStore.java (optional)

exception/
    GlobalExceptionHandler.java

config/
    RateLimitProperties.java
```

---

## ▶️ Running the Project

### Run (In-Memory Backend)

```bash
.\mvnw.cmd spring-boot:run
```

---

### Quick Test

```bash
curl -i "http://localhost:8080/api/resource?userId=1"
curl -i "http://localhost:8080/api/status?userId=1"
```

---

### Trigger Rate Limit

```bash
powershell -NoProfile -Command "1..6 | ForEach-Object { curl.exe -s -o NUL -w '%{http_code} ' 'http://localhost:8080/api/resource?userId=99' }"
```

---

## 🔄 Redis Mode (Optional)

Start Redis:

```bash
docker run --rm -p 6379:6379 redis:7
```

Update config:

```properties
rate.backend=redis
```

Run again:

```bash
.\mvnw.cmd spring-boot:run
```

---

## 📈 Observability

* Spring Boot Actuator enabled
* Metrics available:

```
/actuator/health
/actuator/metrics
/actuator/metrics/rate_limiter_requests_total
```

---

## 🧠 Design Decisions

* **Sliding Window vs Fixed Window**
  Provides more accurate and fair rate limiting

* **HashMap Storage**
  Enables O(1) user lookup

* **Timestamp List**
  Efficient removal of expired requests

* **HTTP 429 Usage**
  Follows standard API rate limiting semantics

* **Redis Integration**
  Enables distributed rate limiting across multiple instances

---

## 📈 Scalability Considerations

* **In-Memory** → Suitable for single-instance systems
* **Redis** → Supports distributed environments and high traffic
* **Thread Safety** → Handles concurrent requests correctly

---

## 🚀 Use Cases

* API request throttling
* Login attempt limiting
* Payment system protection
* Preventing abuse and traffic spikes

---

## 🚀 Future Improvements

* Token Bucket / Leaky Bucket implementation
* Dynamic user-based rate limits
* API authentication integration
* Monitoring dashboard

---

## 🧠 Learning Outcomes

* Applying DSA (Sliding Window) in backend systems
* Designing scalable API architectures
* Handling concurrency and system limits
* Writing production-ready REST APIs

---
