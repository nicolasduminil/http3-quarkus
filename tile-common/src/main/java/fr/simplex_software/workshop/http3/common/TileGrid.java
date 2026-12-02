package fr.simplex_software.workshop.http3.common;

import java.util.List;
import java.util.stream.IntStream;

public record TileGrid(int z, int x, int y, int size, List<String> tiles)
{
  public static final int MAX_SIZE = 16;

  public static TileGrid of(TileCoordinates origin, int size)
  {
    if (size < 1 || size > MAX_SIZE)
      throw new InvalidTileException("Grid size %d is outside the range 1..%d".formatted(size, MAX_SIZE));
    int extent = TileCoordinates.extent(origin.z());
    List<String> tiles = IntStream.range(0, size * size)
      .mapToObj(i -> new int[]{origin.x() + i % size, origin.y() + i / size})
      .filter(p -> p[0] < extent && p[1] < extent)
      .map(p -> new TileCoordinates(origin.z(), p[0], p[1]).path())
      .toList();
    return new TileGrid(origin.z(), origin.x(), origin.y(), size, tiles);
  }
}
