package fr.simplex_software.workshop.http3.service;

import fr.simplex_software.workshop.http3.common.TileApi;
import fr.simplex_software.workshop.http3.common.TileCoordinates;
import fr.simplex_software.workshop.http3.common.TileMeta;
import fr.simplex_software.workshop.http3.server.ProblemMapper;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.ws.rs.WebApplicationException;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.resteasy.reactive.RestResponse;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

@QuarkusTest
class TileHttp3Test
{
  private static final Duration PAGE_TIMEOUT = Duration.ofSeconds(30);
  private static final int REQUESTS_IN_FLIGHT = 16;

  @RestClient
  TileH3Client client;

  @Test
  void tileArrivesOverQuic()
  {
    RestResponse<byte[]> response = client.tile(3, 2, 1);
    assertThat(response.getStatus()).isEqualTo(200);
    assertThat(response.getHeaderString(TileApi.X_PROTOCOL)).isEqualTo("HTTP/3");
    assertThat(response.getEntity()).startsWith(0x89, 'P', 'N', 'G');
  }

  @Test
  void wholePageIsFetchedInParallelOverQuic() throws Exception
  {
    List<String> tiles = client.grid(4, 4, 4, 8).tiles();
    try (var executor = Executors.newFixedThreadPool(REQUESTS_IN_FLIGHT))
    {
      List<Future<String>> responses = executor.invokeAll(tiles.stream()
        .map(TileCoordinates::fromPath)
        .map(c -> (Callable<String>) () -> client.tile(c.z(), c.x(), c.y())
          .getHeaderString(TileApi.X_PROTOCOL))
        .toList(), PAGE_TIMEOUT.toSeconds(), TimeUnit.SECONDS);
      assertThat(responses)
        .as("tiles still pending after %s", PAGE_TIMEOUT)
        .noneMatch(Future::isCancelled);
      assertThat(responses.stream().map(TileHttp3Test::join).toList())
        .hasSize(64).containsOnly("HTTP/3");
    }
  }

  @Test
  void headerSetSurvivesQpack()
  {
    RestResponse<TileMeta> response = client.meta(3, 2, 1);
    assertThat(response.getHeaderString(TileApi.X_PROTOCOL)).isEqualTo("HTTP/3");
    TileResource.META_HEADERS.forEach((name, value) -> assertThat(response.getHeaderString(name)).isEqualTo(value));
    assertThat(response.getEntity().etag()).isEqualTo(response.getHeaderString("ETag"));
  }

  @Test
  void invalidTileOverQuicIsProblemDetails()
  {
    WebApplicationException e = catchThrowableOfType(WebApplicationException.class, () -> client.meta(2, 4, 0));
    assertThat(e.getResponse().getStatus()).isEqualTo(400);
    assertThat(e.getResponse().getMediaType().toString()).startsWith(ProblemMapper.PROBLEM_JSON);
  }

  private static String join(Future<String> future)
  {
    try
    {
      return future.get();
    }
    catch (Exception e)
    {
      throw new IllegalStateException(e);
    }
  }
}
