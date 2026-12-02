package fr.simplex_software.workshop.http3.map;

import fr.simplex_software.workshop.http3.testing.TileServiceContainer;

import java.util.Map;

public class H2ServiceContainer extends TileServiceContainer
{
  @Override
  protected Map<String, String> environment()
  {
    return Map.of("TILES_ALT_SVC_ENABLED", "false");
  }

  @Override
  protected Map<String, String> config(int quicPort, int tcpOnlyPort)
  {
    return Map.of("tiles.map.h2-service-url", "https://localhost:%d".formatted(tcpOnlyPort));
  }
}
