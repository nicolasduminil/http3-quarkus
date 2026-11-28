package fr.simplex_software.workshop.http3.service;

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;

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
}
