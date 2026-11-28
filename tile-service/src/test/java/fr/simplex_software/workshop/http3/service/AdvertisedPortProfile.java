package fr.simplex_software.workshop.http3.service;

import io.quarkus.test.junit.QuarkusTestProfile;

import java.util.Map;

public class AdvertisedPortProfile implements QuarkusTestProfile {

  static final int ADVERTISED_PORT = 30443;

  @Override
  public Map<String, String> getConfigOverrides() {
    return Map.of("tiles.alt-svc.port", ADVERTISED_PORT + "");
  }
}
