package fr.simplex_software.workshop.http3.map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LabNetworkTest
{
  @TempDir
  Path state;

  private static MapConfig config(Optional<Path> state)
  {
    return new MapConfig()
    {
      public String serviceUrl()
      {
        return "https://localhost:8443";
      }

      public Duration metaTimeout()
      {
        return Duration.ofSeconds(5);
      }

      public Optional<String> h2ServiceUrl()
      {
        return Optional.empty();
      }

      public Optional<Path> netemState()
      {
        return state;
      }

      public Duration netemTimeout()
      {
        return Duration.ofMillis(500);
      }
    };
  }

  @Test
  void profileIsRequestedAndAcknowledgedBySidecar() throws Exception
  {
    LabNetwork network = new LabNetwork(config(Optional.of(state)));
    CompletableFuture<Void> sidecar = CompletableFuture.runAsync(() ->
    {
      try
      {
        Path request = state.resolve("request");
        while (!Files.exists(request))
          Thread.sleep(20);
        Files.writeString(state.resolve("applied"), Files.readString(request));
      }
      catch (Exception e)
      {
        throw new IllegalStateException(e);
      }
    });
    network.apply(NetworkProfile.LOSSY);
    sidecar.get(1, TimeUnit.SECONDS);
    assertThat(Files.readString(state.resolve("request"))).isEqualTo("lossy\n");
    assertThat(network.current()).contains("lossy");
    assertThat(network.available()).isTrue();
  }

  @Test
  void missingAcknowledgementTimesOut()
  {
    LabNetwork network = new LabNetwork(config(Optional.of(state)));
    assertThatThrownBy(() -> network.apply(NetworkProfile.WAN))
      .isInstanceOf(LabNetwork.LabNetworkException.class).hasMessageContaining("did not apply the profile wan within 500 ms");
  }

  @Test
  void networkIsUnavailableWithoutStateDirectory()
  {
    LabNetwork network = new LabNetwork(config(Optional.empty()));
    assertThat(network.available()).isFalse();
    assertThat(network.current()).isEmpty();
    assertThatThrownBy(() -> network.apply(NetworkProfile.LAN)).isInstanceOf(LabNetwork.LabNetworkException.class);
  }
}
