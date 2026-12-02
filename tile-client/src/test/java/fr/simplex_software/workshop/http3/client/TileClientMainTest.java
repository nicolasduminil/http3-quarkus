package fr.simplex_software.workshop.http3.client;

import io.quarkus.test.common.WithTestResource;
import io.quarkus.test.junit.main.QuarkusMainTest;
import io.quarkus.test.junit.main.Launch;
import io.quarkus.test.junit.main.LaunchResult;
import io.quarkus.test.junit.main.QuarkusMainLauncher;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@QuarkusMainTest
@WithTestResource(ClientServiceContainer.class)
class TileClientMainTest
{
  @Test
  @Launch({"h3"})
  void printsTheReport(LaunchResult result)
  {
    assertThat(result.exitCode()).isZero();
    assertThat(result.getOutput()).contains("protocol requested : h3", "protocol observed  : HTTP/3");
  }

  @Test
  void failsOnUnknownProtocol(QuarkusMainLauncher launcher)
  {
    LaunchResult result = launcher.launch("h9");
    assertThat(result.exitCode()).isEqualTo(1);
    assertThat(result.getErrorOutput()).contains("h9");
  }

  @Test
  void failsOnInvalidOrigin(QuarkusMainLauncher launcher)
  {
    assertThat(launcher.launch("h3", "2", "9", "9").exitCode()).isEqualTo(1);
  }

  @Test
  void failsWithoutArguments(QuarkusMainLauncher launcher)
  {
    assertThat(launcher.launch().exitCode()).isEqualTo(2);
  }
}
