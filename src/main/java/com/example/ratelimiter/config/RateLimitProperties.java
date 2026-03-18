package com.example.ratelimiter.config;

import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Config backed by application.properties:
 * - rate.limit=5
 * - rate.window=60000 (milliseconds)
 * - rate.backend=inmemory|redis (bonus)
 */
@Validated
@ConfigurationProperties(prefix = "rate")
public class RateLimitProperties {

  @Min(1)
  private int limit = 5;

  @Min(1)
  private long window = 60_000;

  private String backend = "inmemory";

  public int getLimit() {
    return limit;
  }

  public void setLimit(int limit) {
    this.limit = limit;
  }

  public long getWindow() {
    return window;
  }

  public void setWindow(long window) {
    this.window = window;
  }

  public String getBackend() {
    return backend;
  }

  public void setBackend(String backend) {
    this.backend = backend;
  }
}
