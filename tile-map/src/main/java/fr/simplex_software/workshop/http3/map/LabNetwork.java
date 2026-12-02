package fr.simplex_software.workshop.http3.map;

import jakarta.enterprise.context.ApplicationScoped;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.Optional;

@ApplicationScoped
public class LabNetwork
{
  private static final String REQUEST = "request";
  private static final String APPLIED = "applied";

  private final MapConfig config;

  public LabNetwork(MapConfig config)
  {
    this.config = config;
  }

  public boolean available()
  {
    return config.netemState().isPresent();
  }

  public Optional<String> current()
  {
    return config.netemState().flatMap(LabNetwork::applied);
  }

  public void apply(NetworkProfile profile)
  {
    Path state = config.netemState().orElseThrow(() -> new LabNetworkException("No network emulation is configured"));
    try
    {
      Path request = Files.createTempFile(state, REQUEST, ".tmp");
      Files.writeString(request, "%s\n".formatted(profile.id()));
      Files.move(request, state.resolve(REQUEST), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }
    catch (IOException e)
    {
      throw new LabNetworkException("The network profile could not be requested: %s".formatted(e.getMessage()), e);
    }
    Instant deadline = Instant.now().plus(config.netemTimeout());
    while (!applied(state).filter(profile.id()::equals).isPresent())
    {
      if (Instant.now().isAfter(deadline))
        throw new LabNetworkException("The netem sidecar did not apply the profile %s within %d ms"
          .formatted(profile.id(), config.netemTimeout().toMillis()));
      pause();
    }
  }

  private static Optional<String> applied(Path state)
  {
    try
    {
      Path file = state.resolve(APPLIED);
      return Files.exists(file) ? Optional.of(Files.readString(file).strip()) : Optional.empty();
    }
    catch (IOException e)
    {
      return Optional.empty();
    }
  }

  private static void pause()
  {
    try
    {
      Thread.sleep(100);
    }
    catch (InterruptedException e)
    {
      Thread.currentThread().interrupt();
      throw new LabNetworkException("Interrupted while waiting for the netem sidecar", e);
    }
  }

  public static class LabNetworkException extends RuntimeException
  {

    public LabNetworkException(String message)
    {
      super(message);
    }

    public LabNetworkException(String message, Throwable cause)
    {
      super(message, cause);
    }
  }
}
