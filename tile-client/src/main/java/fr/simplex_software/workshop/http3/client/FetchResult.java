package fr.simplex_software.workshop.http3.client;

import java.time.Duration;
import java.util.Set;

public record FetchResult(String requested, Set<String> observed, int tiles, Duration first, Duration median,
                          Duration total, long bytes) {

  public String report() {
    return """
      protocol requested : %s
      protocol observed  : %s
      tiles fetched      : %d
      first request      : %d ms (connection setup included)
      median of others   : %d ms
      total wall time    : %d ms
      total bytes        : %d""".formatted(requested, String.join(",", observed), tiles, first.toMillis(),
      median.toMillis(), total.toMillis(), bytes);
  }
}
