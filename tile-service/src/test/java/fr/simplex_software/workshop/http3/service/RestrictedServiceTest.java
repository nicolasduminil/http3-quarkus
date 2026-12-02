package fr.simplex_software.workshop.http3.service;

import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.response.Response;
import io.vertx.core.Future;
import io.vertx.core.Vertx;
import io.vertx.core.http.Http3ClientConfig;
import io.vertx.core.http.HttpClientAgent;
import io.vertx.core.http.HttpClientConfig;
import io.vertx.core.http.HttpClientResponse;
import io.vertx.core.http.HttpMethod;
import io.vertx.core.http.HttpVersion;
import io.vertx.core.net.ClientSSLOptions;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.net.URL;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@QuarkusTest
@TestProfile(RestrictedProfile.class)
class RestrictedServiceTest
{
  private static final String OVERSIZED = "x".repeat(RestrictedProfile.MAX_HEADER_SIZE * 2);

  @TestHTTPResource(value = "/", tls = true)
  URL root;

  @Inject
  Vertx vertx;

  @Test
  void altSvcIsAbsentWhenDisabled()
  {
    Response response = given().baseUri(root.toString()).relaxedHTTPSValidation().get("/tiles/3/2/1.png");
    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.header("Alt-Svc")).isNull();
  }

  @Test
  void oversizedHeaderIsRejectedOverHttp11()
  {
    Response response = given().baseUri(root.toString()).relaxedHTTPSValidation()
      .header("X-Padding", OVERSIZED).get("/tiles/3/2/1/meta");
    assertThat(response.statusCode()).isEqualTo(431);
  }

  @Test
  void oversizedHeaderIsRefusedOverHttp3() throws Exception
  {
    HttpClientAgent http3 = vertx.httpClientBuilder()
      .with(new HttpClientConfig().setVersions(List.of(HttpVersion.HTTP_3)).setHttp3Config(new Http3ClientConfig()))
      .with(new ClientSSLOptions().setTrustAll(true).setHostnameVerificationAlgorithm(""))
      .build();
    try
    {
      assertThatThrownBy(() -> status(http3, OVERSIZED).await(5, TimeUnit.SECONDS));
      assertThat(status(http3, "small").await(5, TimeUnit.SECONDS)).isEqualTo(200);
    }
    finally
    {
      http3.close();
    }
  }

  private Future<Integer> status(HttpClientAgent http3, String padding)
  {
    return http3.request(HttpMethod.GET, root.getPort(), "localhost", "/tiles/3/2/1/meta")
      .compose(request -> request.putHeader("X-Padding", padding).send())
      .map(HttpClientResponse::statusCode);
  }
}
