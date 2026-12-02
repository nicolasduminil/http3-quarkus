package fr.simplex_software.workshop.http3.common;

import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import org.jboss.resteasy.reactive.RestResponse;

@Path("/tiles")
public interface TileApi
{
  String IMAGE_PNG = "image/png";
  String X_PROTOCOL = "X-Protocol";

  @GET
  @Path("/{z}/{x}/{y}.png")
  @Produces(IMAGE_PNG)
  RestResponse<byte[]> tile(@PathParam("z") int z, @PathParam("x") int x, @PathParam("y") int y);

  @GET
  @Path("/{z}/{x}/{y}/meta")
  @Produces(MediaType.APPLICATION_JSON)
  RestResponse<TileMeta> meta(@PathParam("z") int z, @PathParam("x") int x, @PathParam("y") int y);

  @GET
  @Path("/grid")
  @Produces(MediaType.APPLICATION_JSON)
  TileGrid grid(@QueryParam("z") int z, @QueryParam("x") int x, @QueryParam("y") int y,
                @QueryParam("size") @DefaultValue("8") int size);
}
