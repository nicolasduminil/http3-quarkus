package fr.simplex_software.workshop.http3.map;

import fr.simplex_software.workshop.http3.common.TileMeta;
import io.smallrye.mutiny.Uni;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;
import org.jboss.resteasy.reactive.RestResponse;

@RegisterRestClient(configKey = "tiles")
@Path("/tiles")
public interface TileMetaClient {

  @GET
  @Path("/{z}/{x}/{y}/meta")
  @Produces(MediaType.APPLICATION_JSON)
  Uni<RestResponse<TileMeta>> meta(@PathParam("z") int z, @PathParam("x") int x, @PathParam("y") int y);
}
