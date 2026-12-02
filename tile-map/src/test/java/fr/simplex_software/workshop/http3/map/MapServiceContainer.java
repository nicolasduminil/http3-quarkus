package fr.simplex_software.workshop.http3.map;

import fr.simplex_software.workshop.http3.testing.TileServiceContainer;

import java.util.Map;

public class MapServiceContainer extends TileServiceContainer {

  @Override
  protected Map<String, String> config(int quicPort, int tcpOnlyPort) {
    return Map.of("tiles.map.service-url", "https://localhost:%d".formatted(quicPort),
      "quarkus.rest-client.tiles.url", "https://localhost:%d".formatted(quicPort));
  }
}
