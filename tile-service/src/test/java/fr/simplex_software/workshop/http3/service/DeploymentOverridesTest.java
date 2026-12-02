package fr.simplex_software.workshop.http3.service;

import fr.simplex_software.workshop.http3.server.ProtocolHeaders;
import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.response.Response;
import org.junit.jupiter.api.Test;

import java.net.URL;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
@TestProfile(DeploymentProfile.class)
class DeploymentOverridesTest
{
  @TestHTTPResource(value = "/", tls = true)
  URL root;

  private Response tile()
  {
    return given().baseUri(root.toString()).relaxedHTTPSValidation().get("/tiles/3/2/1.png");
  }

  @Test
  void altSvcAdvertisesConfiguredPortInsteadOfLocalPort()
  {
    Response response = tile();
    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.header(ProtocolHeaders.ALT_SVC))
      .startsWith("h3=\":%d\"".formatted(DeploymentProfile.ADVERTISED_PORT));
  }

  @Test
  void timingAllowOriginGrantsTheMapOrigin()
  {
    assertThat(tile().header(ProtocolHeaders.TIMING_ALLOW_ORIGIN)).isEqualTo(DeploymentProfile.MAP_ORIGIN);
  }
}
