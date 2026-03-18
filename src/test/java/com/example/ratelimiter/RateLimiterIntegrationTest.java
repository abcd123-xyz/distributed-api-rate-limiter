package com.example.ratelimiter;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.ratelimiter.model.ErrorResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = {
    "rate.backend=inmemory",
    "rate.limit=3",
    "rate.window=60000"
})
class RateLimiterIntegrationTest {

  @Autowired
  private TestRestTemplate rest;

  @Test
  void resource_allowsUpToLimit_thenReturns429WithRetryAfter() {
    long userId = 123;

    for (int i = 0; i < 3; i++) {
      ResponseEntity<String> ok = rest.getForEntity("/api/resource?userId=" + userId, String.class);
      assertThat(ok.getStatusCode()).isEqualTo(HttpStatus.OK);
      assertThat(ok.getHeaders().getFirst("X-RateLimit-Limit")).isEqualTo("3");
      assertThat(ok.getHeaders().getFirst("X-RateLimit-Remaining")).isNotNull();
    }

    ResponseEntity<ErrorResponse> blocked =
        rest.getForEntity("/api/resource?userId=" + userId, ErrorResponse.class);
    assertThat(blocked.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
    assertThat(blocked.getHeaders().getFirst("Retry-After")).isNotBlank();
  }
}

