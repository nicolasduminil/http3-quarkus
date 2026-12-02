package fr.simplex_software.workshop.http3.map;

import fr.simplex_software.workshop.http3.common.TileApi;
import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;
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

import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
class MapHttp3Test
{
  @TestHTTPResource(value = "/", tls = true)
  URL root;

  @Inject
  Vertx vertx;

  @Test
  void pageAndFragmentAreServedOverHttp3() throws Exception
  {
    HttpClientAgent http3 = vertx.httpClientBuilder()
      .with(new HttpClientConfig().setVersions(List.of(HttpVersion.HTTP_3)).setHttp3Config(new Http3ClientConfig()))
      .with(new ClientSSLOptions().setTrustAll(true).setHostnameVerificationAlgorithm(""))
      .build();
    try
    {
      for (String path : List.of("/", "/map?z=5&x=12&y=12"))
      {
        HttpClientResponse response = http3.request(HttpMethod.GET, root.getPort(), "localhost", path)
          .compose(request -> request.send()).await(5, TimeUnit.SECONDS);
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.version()).isEqualTo(HttpVersion.HTTP_3);
        assertThat(response.getHeader(TileApi.X_PROTOCOL)).isEqualTo("HTTP/3");
      }
    }
    finally
    {
      http3.close();
    }
  }
}
