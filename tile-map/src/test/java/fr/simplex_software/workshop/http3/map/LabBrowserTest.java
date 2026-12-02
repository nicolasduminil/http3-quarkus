package fr.simplex_software.workshop.http3.map;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import io.quarkus.test.common.WithTestResource;
import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.net.URL;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
@WithTestResource(MapServiceContainer.class)
@WithTestResource(H2ServiceContainer.class)
class LabBrowserTest
{
  private static final String RUN_DONE = "() => [...document.querySelectorAll('.panel .stats')].every(s => s.querySelector('.total'))";

  private static Playwright playwright;
  private static Browser firefox;

  @TestHTTPResource(value = "/", tls = true)
  URL root;

  @BeforeAll
  static void launch()
  {
    playwright = Playwright.create();
    firefox = playwright.firefox().launch(new BrowserType.LaunchOptions()
      .setFirefoxUserPrefs(Map.of("network.http.http3.disable_when_third_party_roots_found", false)));
  }

  @AfterAll
  static void close()
  {
    playwright.close();
  }

  @Test
  void eachPanelLoadsItsTilesOverItsOwnProtocol()
  {
    try (BrowserContext context = firefox.newContext(new Browser.NewContextOptions().setIgnoreHTTPSErrors(true)))
    {
      Page page = context.newPage();
      page.navigate("%slab".formatted(root));
      page.waitForFunction(RUN_DONE);
      page.click("#run-button");
      page.waitForFunction("() => document.getElementById('run').textContent === '2'");
      page.waitForFunction(RUN_DONE);
      assertThat(page.textContent("#panel-h2 .protocols")).isEqualTo("h2 64");
      assertThat(page.textContent("#panel-h3 .protocols")).isEqualTo("h3 64");
      assertThat(page.textContent("#panel-h3 .total")).endsWith(" ms");
      assertThat(page.locator("#panel-h3 .waterfall div").count()).isEqualTo(64);
    }
  }
}
