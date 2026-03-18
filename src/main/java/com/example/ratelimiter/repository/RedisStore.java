package com.example.ratelimiter.repository;

import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Repository;

/**
 * BONUS: Redis-backed sliding window for distributed rate limiting.
 *
 * We use a ZSET per user:
 * - key: "rl:{userId}"
 * - score/member: timestamp (ms)
 *
 * TTL/expiration:
 * - We set PEXPIRE on every call so idle keys disappear automatically.
 *
 * Atomicity:
 * - Lua script performs "cleanup + count + add" in one atomic operation.
 */
@Repository
@ConditionalOnProperty(name = "rate.backend", havingValue = "redis")
public class RedisStore implements RateLimitStore {
  private static final Logger log = LoggerFactory.getLogger(RedisStore.class);

  private final StringRedisTemplate redis;
  private final DefaultRedisScript<Long> allowScript = new DefaultRedisScript<>(ALLOW_LUA, Long.class);
  private final DefaultRedisScript<List> snapshotScript = new DefaultRedisScript<>(SNAPSHOT_LUA, List.class);

  public RedisStore(StringRedisTemplate redis) {
    this.redis = redis;
  }

  @Override
  public boolean allowAndRecord(long userId, long nowMillis, int limit, long windowMillis) {
    long now = nowMillis;
    String key = key(userId);

    Long allowed = redis.execute(
        allowScript,
        List.of(key),
        String.valueOf(now),
        String.valueOf(windowMillis),
        String.valueOf(limit)
    );

    boolean result = allowed != null && allowed == 1L;
    if (log.isDebugEnabled()) {
      log.debug("Redis allow userId={} allowed={}", userId, result);
    }
    return result;
  }

  @Override
  public WindowSnapshot snapshot(long userId, long nowMillis, long windowMillis) {
    long now = nowMillis;
    String key = key(userId);

    List result = redis.execute(
        snapshotScript,
        List.of(key),
        String.valueOf(now),
        String.valueOf(windowMillis)
    );

    if (result == null || result.isEmpty()) {
      return new WindowSnapshot(0, null);
    }

    // Lua returns {count, oldestTimestampOr0}
    long count = asLong(result.get(0));
    long oldest = result.size() > 1 ? asLong(result.get(1)) : 0L;
    return new WindowSnapshot(Math.toIntExact(count), oldest <= 0 ? null : oldest);
  }

  private static String key(long userId) {
    return "rl:" + userId;
  }

  // returns 1 if allowed else 0
  private static final String ALLOW_LUA = """
      local key = KEYS[1]
      local now = tonumber(ARGV[1])
      local window = tonumber(ARGV[2])
      local limit = tonumber(ARGV[3])

      local cutoff = now - window
      redis.call('ZREMRANGEBYSCORE', key, 0, cutoff)

      local count = redis.call('ZCARD', key)
      if count >= limit then
        redis.call('PEXPIRE', key, window + 1000)
        return 0
      end

      redis.call('ZADD', key, now, now)
      redis.call('PEXPIRE', key, window + 1000)
      return 1
      """;

  // returns {count, oldestTimestampOr0} after cleanup
  private static final String SNAPSHOT_LUA = """
      local key = KEYS[1]
      local now = tonumber(ARGV[1])
      local window = tonumber(ARGV[2])

      local cutoff = now - window
      redis.call('ZREMRANGEBYSCORE', key, 0, cutoff)
      local count = redis.call('ZCARD', key)

      local oldest = 0
      if count > 0 then
        local oldestWithScores = redis.call('ZRANGE', key, 0, 0, 'WITHSCORES')
        if oldestWithScores ~= nil and #oldestWithScores >= 2 then
          oldest = tonumber(oldestWithScores[2]) or 0
        end
      end

      redis.call('PEXPIRE', key, window + 1000)
      return {count, oldest}
      """;

  private static long asLong(Object value) {
    if (value == null) {
      return 0L;
    }
    if (value instanceof Long l) {
      return l;
    }
    if (value instanceof Integer i) {
      return i.longValue();
    }
    return Long.parseLong(Objects.toString(value));
  }
}

