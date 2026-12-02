package fr.simplex_software.workshop.http3.service;

import fr.simplex_software.workshop.http3.common.TileApi;
import fr.simplex_software.workshop.http3.common.TileMeta;
import fr.simplex_software.workshop.http3.server.ProtocolHeaders;
import io.quarkus.test.junit.QuarkusTest;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.resteasy.reactive.RestResponse;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
class TileHttp2Test
{

  @RestClient
  TileH2Client client;

  @Test
  void http2ResponseKeepsEveryHeaderAndAdvertisesHttp3()
  {
    RestResponse<TileMeta> response = client.meta(3, 2, 1);
    assertThat(response.getHeaderString(TileApi.X_PROTOCOL)).isEqualTo("HTTP/2");
    assertThat(response.getHeaderString(ProtocolHeaders.ALT_SVC)).startsWith("h3=\":");
    assertThat(response.getMediaType().toString()).startsWith("application/json");
    TileResource.META_HEADERS.forEach((name, value) -> assertThat(response.getHeaderString(name)).isEqualTo(value));
  }
}
