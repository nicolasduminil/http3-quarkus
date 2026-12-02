package fr.simplex_software.workshop.http3.map;

import io.quarkus.qute.CheckedTemplate;
import io.quarkus.qute.TemplateInstance;
import io.smallrye.common.annotation.Blocking;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

import java.util.List;

@Path("/lab")
@Produces(MediaType.TEXT_HTML)
public class LabResource
{
  public record NetworkStatus(boolean available, String current, String error)
  {
  }

  @CheckedTemplate
  static class Templates
  {
    static native TemplateInstance lab(Viewport viewport, String h3Url, String h2Url, NetworkStatus network,
                                       List<NetworkProfile> profiles);

    static native TemplateInstance lab$network(NetworkStatus network, List<NetworkProfile> profiles);
  }

  private static final List<NetworkProfile> PROFILES = List.of(NetworkProfile.values());

  private final MapConfig config;
  private final LabNetwork network;

  public LabResource(MapConfig config, LabNetwork network)
  {
    this.config = config;
    this.network = network;
  }

  @GET
  public TemplateInstance page(@QueryParam("z") @DefaultValue(Viewport.START) int z,
                               @QueryParam("x") @DefaultValue(Viewport.START) int x, @QueryParam("y") @DefaultValue(Viewport.START) int y)
  {
    return Templates.lab(new Viewport(z, x, y), config.serviceUrl(), config.h2ServiceUrl().orElse(null),
      status(null), PROFILES);
  }

  @POST
  @Path("network")
  @Blocking
  public TemplateInstance network(@QueryParam("profile") String id)
  {
    NetworkProfile profile = NetworkProfile.of(id);
    try
    {
      network.apply(profile);
      return Templates.lab$network(status(null), PROFILES);
    }
    catch (LabNetwork.LabNetworkException e)
    {
      return Templates.lab$network(status(e.getMessage()), PROFILES);
    }
  }

  private NetworkStatus status(String error)
  {
    return new NetworkStatus(network.available(), network.current().orElse("unknown"), error);
  }
}
