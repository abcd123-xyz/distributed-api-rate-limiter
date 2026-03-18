package com.example.ratelimiter.controller;

import com.example.ratelimiter.exception.BadRequestException;
import com.example.ratelimiter.model.ApiResponse;
import com.example.ratelimiter.model.RateLimitStatusResponse;
import com.example.ratelimiter.repository.WindowSnapshot;
import com.example.ratelimiter.service.RateLimiterService;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller → Service → Repository.
 *
 * Required endpoints:
 * - GET /api/resource?userId={id}
 * - GET /api/status?userId={id}
 */
@RestController
@RequestMapping("/api")
public class RateLimiterController {
  private static final Logger log = LoggerFactory.getLogger(RateLimiterController.class);

  private final RateLimiterService service;

  public RateLimiterController(RateLimiterService service) {
    this.service = service;
  }

  @GetMapping("/resource")
  public ResponseEntity<ApiResponse> resource(@RequestParam("userId") Long userId) {
    long id = requireValidUserId(userId);
    log.info("Request /api/resource userId={}", id);

    WindowSnapshot snapshot = service.validateAllowedAndSnapshot(id);
    HttpHeaders headers = rateLimitHeaders(snapshot, service.limit(), service.windowMillis());
    return ResponseEntity.ok()
        .headers(headers)
        .body(new ApiResponse("Success: request allowed for userId=" + id));
  }

  @GetMapping("/status")
  public ResponseEntity<RateLimitStatusResponse> status(@RequestParam("userId") Long userId) {
    long id = requireValidUserId(userId);
    WindowSnapshot snapshot = service.snapshot(id);
    int count = snapshot.count();

    HttpHeaders headers = rateLimitHeaders(snapshot, service.limit(), service.windowMillis());
    return ResponseEntity.ok()
        .headers(headers)
        .body(new RateLimitStatusResponse(id, service.limit(), count, service.windowMillis()));
  }

  private static long requireValidUserId(Long userId) {
    if (userId == null) {
      throw new BadRequestException("userId is required");
    }
    if (userId <= 0) {
      throw new BadRequestException("userId must be a positive number");
    }
    return userId;
  }

  /**
   * Adds commonly used rate limit headers.
   *
   * - X-RateLimit-Limit: max allowed requests in the window
   * - X-RateLimit-Remaining: remaining allowed requests within the active window
   * - X-RateLimit-Reset: epoch seconds when the window fully resets (best-effort)
   */
  private static HttpHeaders rateLimitHeaders(WindowSnapshot snapshot, int limit, long windowMillis) {
    HttpHeaders headers = new HttpHeaders();

    int count = snapshot.count();
    int remaining = Math.max(0, limit - count);
    headers.add("X-RateLimit-Limit", String.valueOf(limit));
    headers.add("X-RateLimit-Remaining", String.valueOf(remaining));

    Long oldest = snapshot.oldestTimestampMillis();
    if (oldest != null) {
      long resetAtMillis = oldest + windowMillis;
      headers.add("X-RateLimit-Reset", String.valueOf(TimeUnit.MILLISECONDS.toSeconds(resetAtMillis)));
    }

    return headers;
  }
}

