package fr.simplex_software.workshop.http3.service;

import fr.simplex_software.workshop.http3.server.ProblemMapper;
import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.Test;

import java.net.URL;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
class TileResourceTest
{
  @TestHTTPResource(value = "/", tls = true)
  URL root;

  private RequestSpecification https()
  {
    return given().baseUri(root.toString()).relaxedHTTPSValidation();
  }

  @Test
  void tileIsPngServedOverHttp11WithAltSvc()
  {
    Response response = https().get("/tiles/3/2/1.png");
    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.contentType()).isEqualTo("image/png");
    assertThat(response.asByteArray()).startsWith(0x89, 'P', 'N', 'G');
    assertThat(response.header("X-Protocol")).isEqualTo("HTTP/1.1");
    assertThat(response.header("Alt-Svc")).startsWith("h3=\":%d\"".formatted(root.getPort()));
    assertThat(response.header("Timing-Allow-Origin")).isNull();
  }

  @Test
  void gridListsEveryTileOfThePage()
  {
    assertThat(https().get("/tiles/grid?z=4&x=4&y=4&size=8").jsonPath().getList("tiles")).hasSize(64);
  }

  @Test
  void gridIsClippedAtTheEdgeOfTheWorld()
  {
    assertThat(https().get("/tiles/grid?z=4&x=12&y=4&size=8").jsonPath().getList("tiles")).hasSize(32);
  }

  @Test
  void metaCarriesTheFullHeaderSet()
  {
    Response response = https().get("/tiles/3/2/1/meta");
    assertThat(response.statusCode()).isEqualTo(200);
    TileResource.META_HEADERS.forEach((name, value) -> assertThat(response.header(name)).isEqualTo(value));
    assertThat(response.jsonPath().getString("etag")).isEqualTo(response.header("ETag"));
  }

  @Test
  void outOfRangeTileIsProblemDetails()
  {
    Response response = https().get("/tiles/2/4/0.png");
    assertThat(response.statusCode()).isEqualTo(400);
    assertThat(response.contentType()).startsWith("application/problem+json");
    assertThat(response.jsonPath().getInt("status")).isEqualTo(400);
    assertThat(response.jsonPath().getString("type")).isEqualTo(ProblemMapper.INVALID_TILE.toString());
  }

  @Test
  void outOfRangeZoomAndGridSizeAreRejected()
  {
    assertThat(https().get("/tiles/19/0/0/meta").statusCode()).isEqualTo(400);
    assertThat(https().get("/tiles/grid?z=4&x=4&y=4&size=17").statusCode()).isEqualTo(400);
  }

  @Test
  void unknownPathIsNotFoundProblem()
  {
    Response response = https().get("/tiles/3/2");
    assertThat(response.statusCode()).isEqualTo(404);
    assertThat(response.contentType()).startsWith("application/problem+json");
    assertThat(response.jsonPath().getInt("status")).isEqualTo(404);
  }

  @Test
  void nonNumericCoordinateIsNotFoundProblem()
  {
    Response response = https().get("/tiles/a/b/c.png");
    assertThat(response.statusCode()).isEqualTo(404);
    assertThat(response.contentType()).startsWith("application/problem+json");
  }
}
