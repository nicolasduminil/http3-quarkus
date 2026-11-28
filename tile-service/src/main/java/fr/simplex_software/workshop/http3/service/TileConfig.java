package fr.simplex_software.workshop.http3.service;

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;
import io.vertx.core.net.QuicClientAddressValidation;

import java.time.Duration;
import java.util.OptionalInt;

@ConfigMapping(prefix = "tiles")
public interface TileConfig {

  @WithDefault("256")
  int size();

  @WithDefault("200")
  int maxIterations();

  @WithDefault("true")
  boolean cache();

  @WithDefault("4096")
  int cacheMaxEntries();

  @WithDefault("Mandelbrot tiles rendered by quarkus-http3-showcase")
  String attribution();

  AltSvc altSvc();

  interface AltSvc {

    @WithDefault("true")
    boolean enabled();

    @WithDefault("1H")
    Duration maxAge();

    OptionalInt port();
  }

  Quic quic();

  interface Quic {

    @WithDefault("BASIC")
    QuicClientAddressValidation addressValidation();
  }
}
