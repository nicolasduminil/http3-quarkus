package fr.simplex_software.workshop.http3.service;

import io.quarkus.test.junit.QuarkusTestProfile;

import java.util.Map;

public class DeploymentProfile implements QuarkusTestProfile
{
  static final int ADVERTISED_PORT = 30443;
  static final String MAP_ORIGIN = "https://localhost:8090";

  @Override
  public Map<String, String> getConfigOverrides()
  {
    return Map.of("tiles.alt-svc.port", String.valueOf(ADVERTISED_PORT),
      "tiles.timing-allow-origin", MAP_ORIGIN);
  }
}
