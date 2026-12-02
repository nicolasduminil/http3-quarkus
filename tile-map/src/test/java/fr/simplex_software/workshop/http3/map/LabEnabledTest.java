package fr.simplex_software.workshop.http3.map;

import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
@TestProfile(LabEnabledTest.Lab.class)
class LabEnabledTest
{
  static final Path STATE = createState();

  public static class Lab implements QuarkusTestProfile
  {
    @Override
    public Map<String, String> getConfigOverrides()
    {
      return Map.of("tiles.map.h2-service-url", "https://h2.test:9443", "tiles.map.netem-state", STATE.toString(),
        "tiles.map.netem-timeout", "1S");
    }
  }

  @TestHTTPResource(value = "/", tls = true)
  URL root;

  @BeforeEach
  void clearState() throws IOException
  {
    Files.deleteIfExists(STATE.resolve("request"));
    Files.deleteIfExists(STATE.resolve("applied"));
  }

  private static Path createState()
  {
    try
    {
      return Files.createDirectories(Path.of("target", "lab-netem").toAbsolutePath());
    }
    catch (IOException e)
    {
      throw new UncheckedIOException(e);
    }
  }

  @Test
  void labShowsBothOriginsWithTheSameTiles()
  {
    String html = given().baseUri(root.toString()).relaxedHTTPSValidation().get("/lab").asString();
    assertThat(html).contains("data-origin=\"https://h2.test:9443\"", "data-origin=\"https://tiles.test:8443\"",
      "id=\"profile-degraded\"");
    assertThat(Pattern.compile("data-path=\"/tiles/4/\\d+/\\d+\\.png\"").matcher(html).results().count()).isEqualTo(128);
  }

  @Test
  void profileChangeIsAcknowledgedBySidecar()
  {
    CompletableFuture.runAsync(() ->
    {
      try
      {
        Path request = STATE.resolve("request");
        while (!Files.exists(request) || !Files.readString(request).strip().equals("wan"))
          Thread.sleep(20);
        Files.writeString(STATE.resolve("applied"), "wan\n");
      }
      catch (Exception e)
      {
        throw new IllegalStateException(e);
      }
    });
    String html = given().baseUri(root.toString()).relaxedHTTPSValidation().post("/lab/network?profile=wan").asString();
    assertThat(html).contains("<strong id=\"current-profile\">wan</strong>").doesNotContain("network-error");
  }

  @Test
  void missingSidecarIsReportedInThePage()
  {
    String html = given().baseUri(root.toString()).relaxedHTTPSValidation().post("/lab/network?profile=degraded").asString();
    assertThat(html).contains("id=\"network-error\"", "did not apply the profile degraded within 1000 ms");
  }
}
