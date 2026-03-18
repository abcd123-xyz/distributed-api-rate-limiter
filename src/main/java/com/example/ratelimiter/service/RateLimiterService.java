package com.example.ratelimiter.service;

import com.example.ratelimiter.config.RateLimitProperties;
import com.example.ratelimiter.exception.RateLimitExceededException;
import com.example.ratelimiter.metrics.RateLimitMetrics;
import com.example.ratelimiter.repository.RateLimitStore;
import com.example.ratelimiter.repository.WindowSnapshot;
import java.time.Clock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Service layer: implements the rate limiting use cases.
 *
 * The sliding-window algorithm itself lives in the repository (where timestamps are stored),
 * but this layer is responsible for:
 * - reading configuration (limit + window)
 * - translating "not allowed" into a domain exception (mapped to HTTP 429)
 */
@Service
public class RateLimiterService {
  private static final Logger log = LoggerFactory.getLogger(RateLimiterService.class);

  private final RateLimitStore store;
  private final RateLimitProperties props;
  private final Clock clock;
  private final RateLimitMetrics metrics;

  public RateLimiterService(RateLimitStore store, RateLimitProperties props, Clock clock, RateLimitMetrics metrics) {
    this.store = store;
    this.props = props;
    this.clock = clock;
    this.metrics = metrics;
  }

  public void validateAllowed(long userId) {
    long now = clock.millis();
    boolean allowed = store.allowAndRecord(userId, now, props.getLimit(), props.getWindow());
    if (!allowed) {
      log.info("Blocked userId={} (limit={} windowMs={})", userId, props.getLimit(), props.getWindow());
      WindowSnapshot snapshot = store.snapshot(userId, now, props.getWindow());
      Long retryAfter = computeRetryAfterSeconds(snapshot, now, props.getWindow());
      metrics.blocked();
      throw new RateLimitExceededException(
          "Too many requests: max " + props.getLimit() + " requests per " + props.getWindow() + "ms",
          retryAfter
      );
    }
    metrics.allowed();
  }

  /**
   * Same as {@link #validateAllowed(long)} but returns the window snapshot after the attempt.
   * If blocked, throws {@link RateLimitExceededException}.
   */
  public WindowSnapshot validateAllowedAndSnapshot(long userId) {
    validateAllowed(userId);
    return snapshot(userId);
  }

  public int currentCount(long userId) {
    WindowSnapshot snapshot = store.snapshot(userId, clock.millis(), props.getWindow());
    return snapshot.count();
  }

  /**
   * Computes the current sliding-window snapshot (after cleanup).
   * Used by the controller to publish standard rate limit headers.
   */
  public WindowSnapshot snapshot(long userId) {
    return store.snapshot(userId, clock.millis(), props.getWindow());
  }

  public int limit() {
    return props.getLimit();
  }

  public long windowMillis() {
    return props.getWindow();
  }

  private static Long computeRetryAfterSeconds(WindowSnapshot snapshot, long nowMillis, long windowMillis) {
    Long oldest = snapshot.oldestTimestampMillis();
    if (oldest == null) {
      return null;
    }
    long waitMillis = (oldest + windowMillis) - nowMillis;
    if (waitMillis <= 0) {
      return 0L;
    }
    return (long) Math.ceil(waitMillis / 1000.0);
  }
}

