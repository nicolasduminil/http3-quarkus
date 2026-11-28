package fr.simplex_software.workshop.http3.service;

import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.response.Response;
import org.junit.jupiter.api.Test;

import java.net.URL;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
@TestProfile(AdvertisedPortProfile.class)
class AdvertisedPortTest {

  @TestHTTPResource(value = "/", tls = true)
  URL root;

  @Test
  void altSvcAdvertisesConfiguredPortInsteadOfLocalPort() {
    Response response = given().baseUri(root.toString()).relaxedHTTPSValidation().get("/tiles/3/2/1.png");
    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.header("Alt-Svc"))
      .startsWith("h3=\":" + AdvertisedPortProfile.ADVERTISED_PORT + "\"");
  }
}
