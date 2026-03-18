package com.example.ratelimiter.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class RateLimitMetrics {
  private final Counter allowed;
  private final Counter blocked;

  public RateLimitMetrics(MeterRegistry registry) {
    this.allowed = Counter.builder("rate_limiter_requests_total")
        .tag("result", "allowed")
        .description("Total rate limiter decisions")
        .register(registry);
    this.blocked = Counter.builder("rate_limiter_requests_total")
        .tag("result", "blocked")
        .description("Total rate limiter decisions")
        .register(registry);
  }

  public void allowed() {
    allowed.increment();
  }

  public void blocked() {
    blocked.increment();
  }
}

