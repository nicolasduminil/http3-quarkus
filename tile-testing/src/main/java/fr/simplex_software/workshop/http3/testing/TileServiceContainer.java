package fr.simplex_software.workshop.http3.testing;

import com.github.dockerjava.api.model.ExposedPort;
import com.github.dockerjava.api.model.Ports;
import io.quarkus.test.common.QuarkusTestResourceLifecycleManager;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.MountableFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.ServerSocket;
import java.util.Map;

public abstract class TileServiceContainer implements QuarkusTestResourceLifecycleManager
{

  private static final int CONTAINER_PORT = 8443;

  private GenericContainer<?> container;

  protected abstract Map<String, String> config(int quicPort, int tcpOnlyPort);

  protected Map<String, String> environment()
  {
    return Map.of();
  }

  @Override
  public Map<String, String> start()
  {
    int quicPort = freePort();
    int tcpOnlyPort = freePort();
    container = new GenericContainer<>("simplex-software/tile-service:1.0.1")
      .withEnv("TLS_KEYSTORE_PASSWORD", "changeit")
      .withEnv("TILES_ALT_SVC_PORT", String.valueOf(quicPort))
      .withEnv("TILES_TIMING_ALLOW_ORIGIN", "*")
      .withEnv(environment())
      .withCopyFileToContainer(MountableFile.forClasspathResource("tile-service.p12", 0644),
        "/certs/tile-service.p12")
      .withCreateContainerCmdModifier(cmd ->
      {
        Ports bindings = cmd.getHostConfig().getPortBindings();
        bindings.bind(ExposedPort.tcp(CONTAINER_PORT), Ports.Binding.bindPort(quicPort));
        bindings.bind(ExposedPort.udp(CONTAINER_PORT), Ports.Binding.bindPort(quicPort));
        bindings.bind(ExposedPort.tcp(CONTAINER_PORT), Ports.Binding.bindPort(tcpOnlyPort));
      })
      .waitingFor(Wait.forLogMessage(".*HTTP/3 \\(QUIC/UDP\\) available.*", 1));
    container.start();
    return config(quicPort, tcpOnlyPort);
  }

  @Override
  public void stop()
  {
    if (container != null)
      container.stop();
  }

  private static int freePort()
  {
    try (ServerSocket socket = new ServerSocket(0))
    {
      return socket.getLocalPort();
    }
    catch (IOException e)
    {
      throw new UncheckedIOException(e);
    }
  }
}
