package fr.simplex_software.workshop.http3.map;

import fr.simplex_software.workshop.http3.common.InvalidTileException;
import fr.simplex_software.workshop.http3.common.TileCoordinates;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ViewportTest
{
  private static final Viewport START = new Viewport(4, 4, 4);

  @Test
  void startViewportShowsSixtyFourTilesFromItsOrigin()
  {
    assertThat(START.size()).isEqualTo(8);
    assertThat(START.tiles()).hasSize(64).startsWith("/tiles/4/4/4.png").endsWith("/tiles/4/11/11.png");
    assertThat(START.query()).isEqualTo("z=4&x=4&y=4");
  }

  @Test
  void zoomKeepsTheCentre()
  {
    assertThat(START.zoomIn()).isEqualTo(new Viewport(5, 12, 12));
    assertThat(START.zoomIn().zoomOut()).isEqualTo(START);
    assertThat(START.zoomOut()).isEqualTo(new Viewport(3, 0, 0));
  }

  @Test
  void zoomStopsAtTheLimits()
  {
    Viewport deepest = new Viewport(TileCoordinates.MAX_ZOOM, 0, 0);
    assertThat(deepest.zoomIn()).isSameAs(deepest);
    Viewport whole = new Viewport(0, 0, 0);
    assertThat(whole.zoomOut()).isSameAs(whole);
    assertThat(whole.tiles()).containsExactly("/tiles/0/0/0.png");
  }

  @Test
  void smallZoomLevelsShowTheWholeMap()
  {
    Viewport one = new Viewport(1, 0, 0);
    assertThat(one.size()).isEqualTo(2);
    assertThat(one.tiles()).hasSize(4);
    assertThat(one.pan(1, 1)).isEqualTo(one);
  }

  @ParameterizedTest
  @CsvSource({"4, 4, 1, 0, 8, 4", "4, 4, 0, -1, 4, 0", "0, 0, -1, -1, 0, 0", "8, 8, 1, 1, 8, 8", "6, 2, -1, 1, 2, 6"})
  void panMovesByHalfAWindowAndStopsAtTheEdges(int x, int y, int dx, int dy, int expectedX, int expectedY)
  {
    assertThat(new Viewport(4, x, y).pan(dx, dy)).isEqualTo(new Viewport(4, expectedX, expectedY));
  }

  @ParameterizedTest
  @CsvSource({"19, 0, 0", "-1, 0, 0", "4, 9, 0", "4, 0, 9", "4, -1, 0"})
  void invalidViewportIsRejected(int z, int x, int y)
  {
    assertThatThrownBy(() -> new Viewport(z, x, y)).isInstanceOf(InvalidTileException.class);
  }
}
