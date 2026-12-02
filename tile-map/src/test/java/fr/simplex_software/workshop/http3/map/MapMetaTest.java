package fr.simplex_software.workshop.http3.map;

import io.quarkus.test.common.WithTestResource;
import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import java.net.URL;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
@WithTestResource(MapServiceContainer.class)
class MapMetaTest
{
  @TestHTTPResource(value = "/", tls = true)
  URL root;

  @Test
  void metadataTravelsFromTileServiceOverHttp3()
  {
    String html = given().baseUri(root.toString()).relaxedHTTPSValidation().get("/meta?z=3&x=2&y=1").asString();
    assertThat(html).startsWith("<h2>Tile 3/2/1</h2>")
      .contains("<strong id=\"meta-protocol\">HTTP/3</strong>", "<dd id=\"meta-etag\">&quot;3-2-1-")
      .doesNotContain("meta-error");
  }
}
