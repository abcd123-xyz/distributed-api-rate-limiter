package com.example.ratelimiter.repository;

public interface RateLimitStore {
  /**
   * Sliding-window check for a single request.
   *
   * Implementations must:
   * - remove timestamps older than (now - windowMillis)
   * - if remaining < limit: record the request timestamp and return true
   * - else return false
   */
  boolean allowAndRecord(long userId, long nowMillis, int limit, long windowMillis);

  /**
   * Returns the number of requests currently within the active window.
   * Implementations should also perform window cleanup.
   */
  WindowSnapshot snapshot(long userId, long nowMillis, long windowMillis);
}
