package fr.simplex_software.workshop.http3.client;

import fr.simplex_software.workshop.http3.testing.TileServiceContainer;

import java.util.Map;

public class ClientServiceContainer extends TileServiceContainer {

  @Override
  protected Map<String, String> config(int quicPort, int tcpOnlyPort) {
    return Map.of(
      "tiles.url", "https://localhost:" + quicPort,
      "quarkus.rest-client.tiles-h3-down.url", "https://localhost:" + tcpOnlyPort);
  }
}
