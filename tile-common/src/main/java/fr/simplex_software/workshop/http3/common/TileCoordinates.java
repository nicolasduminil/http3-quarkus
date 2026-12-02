package fr.simplex_software.workshop.http3.common;

import java.util.regex.Pattern;

public record TileCoordinates(int z, int x, int y)
{
  private static final Pattern PATH = Pattern.compile("/tiles/(\\d+)/(\\d+)/(\\d+)\\.png");

  public static final int MAX_ZOOM = 18;

  public TileCoordinates
  {
    if (z < 0 || z > MAX_ZOOM)
      throw new InvalidTileException("Zoom level %d is outside the range 0..%d".formatted(z, MAX_ZOOM));
    int extent = extent(z);
    if (x < 0 || x >= extent || y < 0 || y >= extent)
      throw new InvalidTileException("Tile %d/%d is outside the range 0..%d at zoom %d".formatted(x, y, extent - 1, z));
  }

  public static int extent(int z)
  {
    return 1 << z;
  }

  public static TileCoordinates fromPath(String path)
  {
    var matcher = PATH.matcher(path);
    if (!matcher.matches())
      throw new InvalidTileException("'%s' is not a tile path".formatted(path));
    return new TileCoordinates(Integer.parseInt(matcher.group(1)), Integer.parseInt(matcher.group(2)),
      Integer.parseInt(matcher.group(3)));
  }

  public String path()
  {
    return "/tiles/%d/%d/%d.png".formatted(z, x, y);
  }
}
