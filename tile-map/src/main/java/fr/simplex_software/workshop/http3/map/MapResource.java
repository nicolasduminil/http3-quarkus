package fr.simplex_software.workshop.http3.map;

import fr.simplex_software.workshop.http3.common.TileApi;
import fr.simplex_software.workshop.http3.common.TileCoordinates;
import fr.simplex_software.workshop.http3.common.TileMeta;
import io.quarkus.qute.CheckedTemplate;
import io.quarkus.qute.TemplateInstance;
import io.smallrye.mutiny.TimeoutException;
import io.smallrye.mutiny.Uni;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.logging.Logger;

@Path("/")
@Produces(MediaType.TEXT_HTML)
public class MapResource
{
  private static final Logger LOG = Logger.getLogger(MapResource.class);

  @CheckedTemplate
  static class Templates
  {
    static native TemplateInstance index(Viewport viewport, String serviceUrl);

    static native TemplateInstance index$map(Viewport viewport, String serviceUrl);

    static native TemplateInstance index$meta(TileCoordinates tile, TileMeta meta, String protocol, long millis);

    static native TemplateInstance index$metaFailure(TileCoordinates tile, String reason);
  }

  private final MapConfig config;
  private final TileMetaClient tiles;

  public MapResource(MapConfig config, @RestClient TileMetaClient tiles)
  {
    this.config = config;
    this.tiles = tiles;
  }

  @GET
  public TemplateInstance page(@QueryParam("z") @DefaultValue(Viewport.START) int z,
                               @QueryParam("x") @DefaultValue(Viewport.START) int x, @QueryParam("y") @DefaultValue(Viewport.START) int y)
  {
    return Templates.index(new Viewport(z, x, y), config.serviceUrl());
  }

  @GET
  @Path("map")
  public TemplateInstance map(@QueryParam("z") @DefaultValue(Viewport.START) int z,
                              @QueryParam("x") @DefaultValue(Viewport.START) int x, @QueryParam("y") @DefaultValue(Viewport.START) int y)
  {
    return Templates.index$map(new Viewport(z, x, y), config.serviceUrl());
  }

  @GET
  @Path("meta")
  public Uni<TemplateInstance> meta(@QueryParam("z") int z, @QueryParam("x") int x, @QueryParam("y") int y)
  {
    TileCoordinates tile = new TileCoordinates(z, x, y);
    long start = System.nanoTime();
    return tiles.meta(z, x, y)
      .ifNoItem().after(config.metaTimeout()).fail()
      .map(response -> Templates.index$meta(tile, response.getEntity(), response.getHeaderString(TileApi.X_PROTOCOL),
        (System.nanoTime() - start) / 1_000_000))
      .onFailure().recoverWithItem(failure -> Templates.index$metaFailure(tile, reason(failure)));
  }

  private String reason(Throwable failure)
  {
    LOG.warnf("Metadata request to tile-service failed: %s", failure.toString());
    return switch (failure)
    {
      case TimeoutException timeout -> "tile-service sent no response within %d ms"
        .formatted(config.metaTimeout().toMillis());
      case WebApplicationException web -> "tile-service answered with the status %d"
        .formatted(web.getResponse().getStatus());
      default -> "tile-service could not be reached";
    };
  }
}
