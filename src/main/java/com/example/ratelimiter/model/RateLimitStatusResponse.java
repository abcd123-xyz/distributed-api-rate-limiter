package com.example.ratelimiter.model;

public record RateLimitStatusResponse(
    long userId,
    int limit,
    int currentCount,
    long windowMillis
) {}

