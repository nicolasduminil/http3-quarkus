package fr.simplex_software.workshop.http3.client;

import fr.simplex_software.workshop.http3.common.TileApi;
import fr.simplex_software.workshop.http3.common.TileCoordinates;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.resteasy.reactive.RestResponse;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

@ApplicationScoped
public class TileFetcher {

  private final Map<String, TileApi> clients;

  public TileFetcher(@RestClient TileH1Client h1, @RestClient TileH2Client h2, @RestClient TileH3Client h3) {
    this.clients = Map.of("h1", h1, "h2", h2, "h3", h3);
  }

  public FetchResult fetch(String protocol, int z, int x, int y, int size) throws InterruptedException {
    TileApi api = clients.get(protocol);
    if (api == null)
      throw new IllegalArgumentException("Unknown protocol '%s', expected one of h1, h2, h3".formatted(protocol));
    long start = System.nanoTime();
    var grid = api.grid(z, x, y, size);
    Duration first = Duration.ofNanos(System.nanoTime() - start);
    try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
      List<Callable<Timed>> jobs = grid.tiles().stream().<Callable<Timed>>map(path -> () -> timed(api, path)).toList();
      List<Timed> results = new ArrayList<>();
      for (Future<Timed> future : executor.invokeAll(jobs))
        results.add(get(future));
      Duration total = Duration.ofNanos(System.nanoTime() - start);
      List<Duration> durations = results.stream().map(Timed::duration).sorted().toList();
      return new FetchResult(protocol, new TreeSet<>(results.stream().map(Timed::protocol).toList()), results.size(),
        first, durations.get(durations.size() / 2), total, results.stream().mapToLong(Timed::bytes).sum());
    }
  }

  private static Timed timed(TileApi api, String path) {
    TileCoordinates c = TileCoordinates.fromPath(path);
    long start = System.nanoTime();
    RestResponse<byte[]> response = api.tile(c.z(), c.x(), c.y());
    return new Timed(Duration.ofNanos(System.nanoTime() - start), response.getHeaderString(TileApi.X_PROTOCOL),
      response.getEntity().length);
  }

  private static Timed get(Future<Timed> future) throws InterruptedException {
    try {
      return future.get();
    } catch (ExecutionException e) {
      throw e.getCause() instanceof RuntimeException r ? r : new IllegalStateException(e.getCause());
    }
  }

  private record Timed(Duration duration, String protocol, long bytes) {
  }
}
