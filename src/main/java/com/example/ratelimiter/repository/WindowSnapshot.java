package com.example.ratelimiter.repository;

/**
 * Snapshot of a user's current sliding window after cleanup.
 *
 * @param count number of requests currently inside the active window
 * @param oldestTimestampMillis oldest request timestamp inside the window, or null if count == 0
 */
public record WindowSnapshot(int count, Long oldestTimestampMillis) {}

