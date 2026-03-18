# Distributed API Rate Limiter (Spring Boot)

Standalone Java Spring Boot backend implementing a **sliding-window** API rate limiter **per userId**.

This repo is designed to be interview-ready: clean layered architecture, clear algorithm, thread safety, strong HTTP semantics, and optional Redis support for distributed deployments.

## Tech stack

- Java + Spring Boot
- Maven (via **Maven Wrapper**: `mvnw.cmd`)
- REST APIs
- In-memory storage (timestamps per user)
- Bonus: Redis backend for distributed rate limiting

## Features

- Layered architecture: **Controller → Service → Repository**
- Sliding Window algorithm using per-user timestamps
- Thread-safe (supports concurrent users/requests)
- Returns **HTTP 429** when limit exceeded
- Configurable limits via `application.properties`
- Bonus: Optional **Redis** backend with TTL for distributed rate limiting
- Rate-limit headers:
  - `X-RateLimit-Limit`
  - `X-RateLimit-Remaining`
  - `X-RateLimit-Reset` (epoch seconds; best-effort)
  - `Retry-After` on 429
- Observability:
  - Spring Boot Actuator + Micrometer counter `rate_limiter_requests_total{result="allowed|blocked"}`

## Project structure

The implementation follows the required layered architecture:

- `controller/RateLimiterController.java`
- `service/RateLimiterService.java`
- `repository/InMemoryStore.java`
- `exception/GlobalExceptionHandler.java`
- `config/RateLimitProperties.java`

Bonus:
- `repository/RedisStore.java`

## API endpoints

### 1) `GET /api/resource?userId={id}`

- **200 OK** if allowed
- **429 Too Many Requests** if exceeded

Response headers (both 200 and 429):
- `X-RateLimit-Limit`
- `X-RateLimit-Remaining`
- `X-RateLimit-Reset` (epoch seconds; present when there is at least 1 request in window)

On **429**, also includes:
- `Retry-After` (seconds until the next request should be allowed)

### 2) `GET /api/status?userId={id}`

Returns the current request count inside the active window, plus rate-limit headers.

## Configuration

Edit `src/main/resources/application.properties`:

- `rate.limit` (default `5`)
- `rate.window` (default `60000`, milliseconds)
- `rate.backend` (`inmemory` or `redis`)

Redis (only used when `rate.backend=redis`):
- `spring.data.redis.host`
- `spring.data.redis.port`

## Run (in-memory backend)

From the project root:

```bash
.\mvnw.cmd spring-boot:run
```

Test quickly:

```bash
curl -i "http://localhost:8080/api/resource?userId=1"
curl -i "http://localhost:8080/api/status?userId=1"
```

Trigger rate limit (6th should return 429 when `rate.limit=5`):

```bash
powershell -NoProfile -Command "1..6 | ForEach-Object { curl.exe -s -o NUL -w '%{http_code} ' 'http://localhost:8080/api/resource?userId=99' }"
```

## Run (Redis backend, bonus)

1) Start Redis (Docker example):

```bash
docker run --rm -p 6379:6379 redis:7
```

2) Set in `application.properties`:

- `rate.backend=redis`

3) Run:

```bash
.\mvnw.cmd spring-boot:run
```

## Metrics (Actuator)

The following endpoints are enabled:
- `GET /actuator/health`
- `GET /actuator/metrics`
- `GET /actuator/metrics/rate_limiter_requests_total`

Example:

```bash
curl "http://localhost:8080/actuator/metrics/rate_limiter_requests_total"
```

## Run tests

```bash
.\mvnw.cmd test
```

## How Sliding Window works (high level)

For each user:

1) Keep a collection of request timestamps (ms), in ascending order.
2) On every request, remove timestamps older than \(now - window\).
3) If remaining count is less than `rate.limit`, allow and record the request.
4) Otherwise block and return **429**.

## Notes for interviews

- In-memory implementation conceptually uses `HashMap<Long, List<Long>>` (userId → timestamps).
- Expired entries are removed from the **head** of the list (efficient cleanup).
- Redis implementation uses a **ZSET** per user and Lua scripts for atomicity + TTL expiration.

