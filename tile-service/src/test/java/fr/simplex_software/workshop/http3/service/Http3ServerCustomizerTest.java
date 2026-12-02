package fr.simplex_software.workshop.http3.service;

import fr.simplex_software.workshop.http3.server.Http3ServerCustomizer;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import io.quarkus.vertx.http.HttpServerConfigCustomizer;
import io.vertx.core.http.HttpServerConfig;
import io.vertx.core.net.QuicClientAddressValidation;
import io.vertx.core.net.ServerSSLOptions;
import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
@TestProfile(Http3ServerCustomizerTest.NoRetry.class)
class Http3ServerCustomizerTest
{
  public static class NoRetry implements QuarkusTestProfile
  {
    @Override
    public Map<String, String> getConfigOverrides()
    {
      return Map.of("tiles.quic.address-validation", "NONE");
    }
  }

  @Inject
  @Any
  Instance<HttpServerConfigCustomizer> customizers;

  @RestClient
  TileH3Client client;

  @Test
  void configuredValidationReachesTheQuicServerConfig()
  {
    HttpServerConfig server = new HttpServerConfig();
    assertThat(server.getQuicConfig().getClientAddressValidation()).isEqualTo(QuicClientAddressValidation.BASIC);
    customizers.select(Http3ServerCustomizer.class).get().customizeHttpsServer(server, new ServerSSLOptions());
    assertThat(server.getQuicConfig().getClientAddressValidation()).isEqualTo(QuicClientAddressValidation.NONE);
  }

  @Test
  void http3StillWorksWithoutRetry()
  {
    assertThat(client.tile(3, 2, 1).getStatus()).isEqualTo(200);
  }
}
