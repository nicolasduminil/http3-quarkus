package fr.simplex_software.workshop.http3.server;

import fr.simplex_software.workshop.http3.common.InvalidTileException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import org.jboss.logging.Logger;

import java.net.URI;

@Provider
public class ProblemMapper implements ExceptionMapper<RuntimeException>
{
  public static final String PROBLEM_JSON = "application/problem+json";
  public static final URI INVALID_TILE = URI.create("https://simplex-software.fr/problems/invalid-tile");

  private static final Logger LOG = Logger.getLogger(ProblemMapper.class);

  public record Problem(URI type, String title, int status, String detail)
  {
  }

  @Override
  public Response toResponse(RuntimeException e)
  {
    Problem problem = switch (e)
    {
      case InvalidTileException invalid -> new Problem(INVALID_TILE, "Invalid tile", 400, invalid.getMessage());
      case WebApplicationException web -> new Problem(URI.create("about:blank"),
        web.getResponse().getStatusInfo().getReasonPhrase(), web.getResponse().getStatus(), null);
      default ->
      {
        LOG.error("Unexpected failure", e);
        yield new Problem(URI.create("about:blank"), "Internal Server Error", 500, null);
      }
    };
    return Response.status(problem.status()).type(PROBLEM_JSON).entity(problem).build();
  }
}
