package fr.simplex_software.workshop.http3.map;

import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import org.junit.jupiter.api.Test;

import java.net.URL;
import java.time.Duration;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
@TestProfile(UnreachableServiceTest.NoTileService.class)
class UnreachableServiceTest
{
  public static class NoTileService implements QuarkusTestProfile
  {
    @Override
    public Map<String, String> getConfigOverrides()
    {
      return Map.of("quarkus.rest-client.tiles.url", "https://localhost:1", "tiles.map.meta-timeout", "2S");
    }
  }

  @TestHTTPResource(value = "/", tls = true)
  URL root;

  @Test
  void unreachableTileServiceGivesAnErrorFragmentWithinTheTimeout()
  {
    long start = System.nanoTime();
    String html = given().baseUri(root.toString()).relaxedHTTPSValidation().get("/meta?z=3&x=2&y=1").asString();
    Duration elapsed = Duration.ofNanos(System.nanoTime() - start);
    assertThat(html).startsWith("<h2>Tile 3/2/1</h2>").containsPattern("<p id=\"meta-error\">tile-service (sent no response within 2000 ms|could not be reached)</p>");
    assertThat(elapsed).isLessThan(Duration.ofSeconds(4));
  }
}
