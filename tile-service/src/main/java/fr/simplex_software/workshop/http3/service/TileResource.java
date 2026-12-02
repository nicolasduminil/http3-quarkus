package fr.simplex_software.workshop.http3.service;

import fr.simplex_software.workshop.http3.common.TileApi;
import fr.simplex_software.workshop.http3.common.TileCoordinates;
import fr.simplex_software.workshop.http3.common.TileGrid;
import fr.simplex_software.workshop.http3.common.TileMeta;
import org.jboss.resteasy.reactive.RestResponse;
import org.jboss.resteasy.reactive.RestResponse.ResponseBuilder;

import java.util.Map;

public class TileResource implements TileApi
{
  static final Map<String, String> META_HEADERS = Map.of(
    "Cache-Control", "public, max-age=86400, stale-while-revalidate=3600",
    "Last-Modified", "Wed, 25 Nov 2026 00:00:00 GMT",
    "Content-Security-Policy", "default-src 'self'; img-src 'self' data:; script-src 'self'; style-src 'self' 'unsafe-inline'; frame-ancestors 'none'",
    "Strict-Transport-Security", "max-age=63072000; includeSubDomains; preload",
    "X-Content-Type-Options", "nosniff",
    "Referrer-Policy", "strict-origin-when-cross-origin",
    "Permissions-Policy", "geolocation=(), camera=(), microphone=(), payment=()",
    "Access-Control-Allow-Origin", "https://maps.simplex-software.example",
    "Vary", "Accept-Encoding, Origin",
    "X-Tile-Attribution", "Mandelbrot tiles rendered by quarkus-http3-showcase, licensed CC BY 4.0, https://creativecommons.org/licenses/by/4.0/");

  private final TileRenderer renderer;
  private final TileConfig config;

  public TileResource(TileRenderer renderer, TileConfig config)
  {
    this.renderer = renderer;
    this.config = config;
  }

  @Override
  public RestResponse<byte[]> tile(int z, int x, int y)
  {
    TileCoordinates tile = new TileCoordinates(z, x, y);
    return ResponseBuilder.ok(renderer.render(tile)).header("ETag", renderer.etag(tile)).build();
  }

  @Override
  public RestResponse<TileMeta> meta(int z, int x, int y)
  {
    TileCoordinates tile = new TileCoordinates(z, x, y);
    String etag = renderer.etag(tile);
    ResponseBuilder<TileMeta> response = ResponseBuilder.ok(new TileMeta(z, x, y, etag, config.attribution()));
    META_HEADERS.forEach(response::header);
    return response.header("ETag", etag).build();
  }

  @Override
  public TileGrid grid(int z, int x, int y, int size)
  {
    return TileGrid.of(new TileCoordinates(z, x, y), size);
  }
}
