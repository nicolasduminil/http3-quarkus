package fr.simplex_software.workshop.http3.map;

import fr.simplex_software.workshop.http3.server.ProblemMapper;
import fr.simplex_software.workshop.http3.server.ProtocolHeaders;
import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.URL;
import java.util.regex.Pattern;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
class MapPageTest {

  private static final Pattern TILE = Pattern.compile("<img src=\"https://tiles\\.test:8443/tiles/\\d+/\\d+/\\d+\\.png\"");

  @TestHTTPResource(value = "/", tls = true)
  URL root;

  private RequestSpecification https() {
    return given().baseUri(root.toString()).relaxedHTTPSValidation();
  }

  @Test
  void pageRendersTheWholeMapWithTheConfiguredServiceUrl() {
    Response response = https().get("/");
    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.contentType()).startsWith("text/html");
    assertThat(response.header(ProtocolHeaders.ALT_SVC)).startsWith("h3=\":%d\"".formatted(root.getPort()));
    String html = response.asString();
    assertThat(TILE.matcher(html).results().count()).isEqualTo(64);
    assertThat(html).contains("<html", "/_static/htmx.org/dist/htmx.min.js", "src=\"https://tiles.test:8443/tiles/4/4/4.png\"");
    assertThat(html).contains("hx-get=\"/meta?z=4&amp;x=4&amp;y=4\"", "<aside id=\"meta\">");
  }

  @Test
  void fragmentRendersTheMapOnly() {
    String html = https().get("/map?z=5&x=12&y=12").asString();
    assertThat(html).startsWith("<section id=\"map\">").doesNotContain("<html")
      .contains("Zoom 5, origin 12/12", "/tiles/5/12/12.png", "hx-get=\"/map?z=6&amp;x=28&amp;y=28\"");
  }

  @Test
  void movesBlockedAtTheEdgeAreDisabled() {
    String html = https().get("/map?z=4&x=0&y=0").asString();
    assertThat(html).containsPattern("id=\"west\"[^>]*disabled").containsPattern("id=\"north\"[^>]*disabled")
      .doesNotContainPattern("id=\"east\"[^>]*disabled");
  }

  @Test
  void htmxIsServedWithoutVersionInItsPath() {
    assertThat(https().get("/_static/htmx.org/dist/htmx.min.js").statusCode()).isEqualTo(200);
  }

  @ParameterizedTest
  @ValueSource(strings = {"/?z=19", "/map?z=4&x=9&y=0", "/map?z=2&x=-1&y=0", "/meta?z=2&x=4&y=0"})
  void invalidViewportIsProblemDetails(String path) {
    Response response = https().get(path);
    assertThat(response.statusCode()).isEqualTo(400);
    assertThat(response.contentType()).startsWith(ProblemMapper.PROBLEM_JSON);
    assertThat(response.jsonPath().getString("type")).isEqualTo(ProblemMapper.INVALID_TILE.toString());
  }
}
