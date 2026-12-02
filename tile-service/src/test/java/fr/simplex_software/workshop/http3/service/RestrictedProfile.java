package fr.simplex_software.workshop.http3.service;

import io.quarkus.test.junit.QuarkusTestProfile;

import java.util.Map;

public class RestrictedProfile implements QuarkusTestProfile
{
  static final int MAX_HEADER_SIZE = 2048;

  @Override
  public Map<String, String> getConfigOverrides()
  {
    return Map.of("tiles.alt-svc.enabled", "false",
      "quarkus.http.limits.max-header-size", String.valueOf(MAX_HEADER_SIZE));
  }
}
