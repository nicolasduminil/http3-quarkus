package fr.simplex_software.workshop.http3.map;

import fr.simplex_software.workshop.http3.server.ProblemMapper;
import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import org.junit.jupiter.api.Test;

import java.net.URL;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
class LabPageTest
{
  @TestHTTPResource(value = "/", tls = true)
  URL root;

  @Test
  void labExplainsWhatItNeedsWithoutSecondOrigin()
  {
    String html = given().baseUri(root.toString()).relaxedHTTPSValidation().get("/lab").asString();
    assertThat(html).contains("id=\"lab-unavailable\"", "tiles.map.h2-service-url").doesNotContain("class=\"panel\"");
  }

  @Test
  void unknownNetworkProfileIsProblemDetails()
  {
    Response response = given().baseUri(root.toString()).relaxedHTTPSValidation().post("/lab/network?profile=satellite");
    assertThat(response.statusCode()).isEqualTo(400);
    assertThat(response.contentType()).startsWith(ProblemMapper.PROBLEM_JSON);
  }
}
