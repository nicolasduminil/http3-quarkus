package fr.simplex_software.workshop.http3.map;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.Route;
import io.quarkus.test.common.WithTestResource;
import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.net.URL;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
@WithTestResource(MapServiceContainer.class)
class MapBrowserTest
{
  private static final String TILES_LABELLED = "() => { const i = [...document.querySelectorAll('#map img')];"
    + " return i.length > 0 && i.every(x => x.dataset.protocol); }";
  private static final String TILE_PROTOCOLS = "() => [...document.querySelectorAll('#map img')].map(x => x.dataset.protocol)";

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
  void pageNavigationAndTilesTravelOverHttp3()
  {
    try (BrowserContext context = firefox.newContext(new Browser.NewContextOptions().setIgnoreHTTPSErrors(true)))
    {
      context.route("**/*", Route::resume);
      Page discovery = context.newPage();
      discovery.navigate(root.toString());
      discovery.waitForFunction(TILES_LABELLED);
      discovery.close();

      Page page = context.newPage();
      page.navigate(root.toString());
      page.waitForFunction(TILES_LABELLED);
      assertThat(page.textContent("#page-protocol")).isEqualTo("h3");
      assertThat(protocols(page)).hasSize(64).containsOnly("h3");

      page.click("#zoom-in");
      page.waitForFunction("() => document.getElementById('position').textContent.startsWith('Zoom 5')");
      page.waitForFunction(TILES_LABELLED);
      assertThat(page.textContent("#update-protocol")).isEqualTo("h3");
      assertThat(protocols(page)).hasSize(64).containsOnly("h3");
      assertThat(page.url()).endsWith("/?z=5&x=12&y=12");

      page.click("#map img >> nth=0");
      page.waitForSelector("#meta-protocol");
      assertThat(page.textContent("#meta-protocol")).isEqualTo("HTTP/3");
      assertThat(page.textContent("#meta h2")).isEqualTo("Tile 5/12/12");
      page.waitForFunction("() => document.getElementById('update-protocol').textContent === 'h3'");
    }
  }

  @SuppressWarnings("unchecked")
  private static List<String> protocols(Page page)
  {
    return (List<String>) page.evaluate(TILE_PROTOCOLS);
  }
}
