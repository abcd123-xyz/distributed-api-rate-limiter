package com.example.ratelimiter.repository;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/**
 * In-memory storage for request timestamps.
 *
 * Conceptually this matches: HashMap&lt;Long, List&lt;Long&gt;&gt;
 * - key: userId
 * - value: list of timestamps in ascending order
 *
 * Implementation details:
 * - ConcurrentHashMap for multi-user concurrency
 * - Per-user lock to ensure atomic cleanup + size check + append
 * - Deque for efficient eviction from the head of the window
 */
@Repository
@ConditionalOnProperty(name = "rate.backend", havingValue = "inmemory", matchIfMissing = true)
public class InMemoryStore implements RateLimitStore {

  private static final class UserWindow {
    private final ReentrantLock lock = new ReentrantLock();
    private final Deque<Long> timestamps = new ArrayDeque<>();
  }

  private final Map<Long, UserWindow> store = new ConcurrentHashMap<>();

  @Override
  public boolean allowAndRecord(long userId, long nowMillis, int limit, long windowMillis) {
    UserWindow window = store.computeIfAbsent(userId, ignored -> new UserWindow());
    window.lock.lock();
    try {
      evictExpired(window.timestamps, nowMillis, windowMillis);
      if (window.timestamps.size() >= limit) {
        return false;
      }
      window.timestamps.addLast(nowMillis);
      return true;
    } finally {
      window.lock.unlock();
    }
  }

  @Override
  public WindowSnapshot snapshot(long userId, long nowMillis, long windowMillis) {
    UserWindow window = store.get(userId);
    if (window == null) {
      return new WindowSnapshot(0, null);
    }
    window.lock.lock();
    try {
      evictExpired(window.timestamps, nowMillis, windowMillis);
      int size = window.timestamps.size();
      if (size == 0) {
        // best-effort cleanup (safe even if another thread recreated it)
        store.remove(userId, window);
        return new WindowSnapshot(0, null);
      }
      return new WindowSnapshot(size, window.timestamps.peekFirst());
    } finally {
      window.lock.unlock();
    }
  }

  /**
   * Sliding Window cleanup:
   * remove all timestamps &lt;= (now - windowMillis) from the head of the deque.
   */
  private static void evictExpired(Deque<Long> timestamps, long nowMillis, long windowMillis) {
    long cutoffExclusive = nowMillis - windowMillis;
    while (!timestamps.isEmpty()) {
      Long oldest = timestamps.peekFirst();
      if (oldest == null || oldest > cutoffExclusive) {
        return;
      }
      timestamps.removeFirst();
    }
  }
}
