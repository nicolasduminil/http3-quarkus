package fr.simplex_software.workshop.http3.map;

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;

import java.nio.file.Path;
import java.time.Duration;
import java.util.Optional;

@ConfigMapping(prefix = "tiles.map")
public interface MapConfig {

  @WithDefault("https://localhost:8443")
  String serviceUrl();

  @WithDefault("5S")
  Duration metaTimeout();

  Optional<String> h2ServiceUrl();

  Optional<Path> netemState();

  @WithDefault("10S")
  Duration netemTimeout();
}
