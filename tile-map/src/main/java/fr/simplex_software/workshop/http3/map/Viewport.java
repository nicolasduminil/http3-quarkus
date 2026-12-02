package fr.simplex_software.workshop.http3.map;

import fr.simplex_software.workshop.http3.common.InvalidTileException;
import fr.simplex_software.workshop.http3.common.TileCoordinates;
import fr.simplex_software.workshop.http3.common.TileGrid;

import java.util.List;

public record Viewport(int z, int x, int y)
{
  public static final String START = "4";
  public static final int MAX_SIZE = 8;

  public Viewport
  {
    new TileCoordinates(z, x, y);
    int limit = limit(z);
    if (x > limit || y > limit)
      throw new InvalidTileException("Viewport origin %d/%d exceeds %d at zoom %d".formatted(x, y, limit, z));
  }

  public int size()
  {
    return size(z);
  }

  public List<String> tiles()
  {
    return TileGrid.of(new TileCoordinates(z, x, y), size()).tiles();
  }

  public List<TileCoordinates> cells()
  {
    return tiles().stream().map(TileCoordinates::fromPath).toList();
  }

  public String query()
  {
    return "z=%d&x=%d&y=%d".formatted(z, x, y);
  }

  public Viewport zoomIn()
  {
    return z == TileCoordinates.MAX_ZOOM ? this : centredOn(z + 1, 2 * centre(x), 2 * centre(y));
  }

  public Viewport zoomOut()
  {
    return z == 0 ? this : centredOn(z - 1, centre(x) / 2, centre(y) / 2);
  }

  public Viewport pan(int dx, int dy)
  {
    int step = Math.max(1, size() / 2);
    return clamped(z, x + dx * step, y + dy * step);
  }

  private double centre(int origin)
  {
    return origin + size() / 2.0;
  }

  private static Viewport centredOn(int z, double cx, double cy)
  {
    double half = size(z) / 2.0;
    return clamped(z, (int) Math.floor(cx - half), (int) Math.floor(cy - half));
  }

  private static Viewport clamped(int z, int x, int y)
  {
    int limit = limit(z);
    return new Viewport(z, Math.clamp(x, 0, limit), Math.clamp(y, 0, limit));
  }

  private static int size(int z)
  {
    return Math.min(MAX_SIZE, TileCoordinates.extent(z));
  }

  private static int limit(int z)
  {
    return TileCoordinates.extent(z) - size(z);
  }
}
