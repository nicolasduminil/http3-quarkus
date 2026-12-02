package fr.simplex_software.workshop.http3.client;

import fr.simplex_software.workshop.http3.common.TileApi;
import io.quarkus.test.common.WithTestResource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.ws.rs.ProcessingException;
import jakarta.ws.rs.WebApplicationException;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;

@QuarkusTest
@WithTestResource(ClientServiceContainer.class)
class TileClientTest
{
  private final TileH1Client h1;
  private final TileH2Client h2;
  private final TileH3Client h3;
  private final TileH3DownClient h3Down;
  private final TileFetcher fetcher;

  TileClientTest(@RestClient TileH1Client h1, @RestClient TileH2Client h2, @RestClient TileH3Client h3,
                 @RestClient TileH3DownClient h3Down, TileFetcher fetcher)
  {
    this.h1 = h1;
    this.h2 = h2;
    this.h3 = h3;
    this.h3Down = h3Down;
    this.fetcher = fetcher;
  }

  @Test
  void eachClientSpeaksItsProtocol()
  {
    assertThat(h1.tile(3, 2, 1).getHeaderString(TileApi.X_PROTOCOL)).isEqualTo("HTTP/1.1");
    assertThat(h2.tile(3, 2, 1).getHeaderString(TileApi.X_PROTOCOL)).isEqualTo("HTTP/2");
    assertThat(h3.tile(3, 2, 1).getHeaderString(TileApi.X_PROTOCOL)).isEqualTo("HTTP/3");
  }

  @ParameterizedTest
  @CsvSource({"h1,HTTP/1.1", "h2,HTTP/2", "h3,HTTP/3"})
  void wholeGridIsFetchedOverTheRequestedProtocol(String requested, String observed) throws Exception
  {
    FetchResult result = fetcher.fetch(requested, 4, 4, 4, 8);
    assertThat(result.tiles()).isEqualTo(64);
    assertThat(result.observed()).containsExactly(observed);
    assertThat(result.bytes()).isPositive();
    assertThat(result.report()).contains(requested, observed);
  }

  @Test
  void unknownProtocolIsRejected()
  {
    assertThatThrownBy(() -> fetcher.fetch("h4", 4, 4, 4, 8)).isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("h4");
  }

  @Test
  void invalidCoordinatesOverQuicAreBadRequest()
  {
    assertThatThrownBy(() -> h3.meta(2, 4, 0)).isInstanceOfSatisfying(WebApplicationException.class,
      e -> assertThat(e.getResponse().getStatus()).isEqualTo(400));
  }

  @Test
  void quicClientFailsWithoutFallingBackToTcp()
  {
    Instant start = Instant.now();
    Throwable failure = catchThrowable(() -> h3Down.tile(3, 2, 1));
    Duration elapsed = Duration.between(start, Instant.now());
    assertThat(failure).isInstanceOf(ProcessingException.class)
      .hasMessageContaining("timeout of 5000 ms").hasMessageContaining("getting a connection");
    assertThat(elapsed).isBetween(Duration.ofMillis(4500), Duration.ofSeconds(10));
  }
}
