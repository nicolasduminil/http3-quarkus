package fr.simplex_software.workshop.http3.service;

import fr.simplex_software.workshop.http3.common.TileCoordinates;
import jakarta.enterprise.context.ApplicationScoped;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@ApplicationScoped
public class TileRenderer
{
  private static final double WORLD_MIN_RE = -2.5;
  private static final double WORLD_MIN_IM = -1.75;
  private static final double WORLD_SPAN = 3.5;

  private final TileConfig config;
  private final Map<TileCoordinates, byte[]> cache = new ConcurrentHashMap<>();

  public TileRenderer(TileConfig config)
  {
    this.config = config;
  }

  public byte[] render(TileCoordinates tile)
  {
    byte[] cached = cache.get(tile);
    if (cached != null)
      return cached;
    byte[] png = draw(tile);
    if (config.cache() && cache.size() < config.cacheMaxEntries())
      cache.putIfAbsent(tile, png);
    return png;
  }

  public String etag(TileCoordinates tile)
  {
    return "\"%d-%d-%d-%d\"".formatted(tile.z(), tile.x(), tile.y(), config.maxIterations());
  }

  private byte[] draw(TileCoordinates tile)
  {
    int size = config.size();
    double span = WORLD_SPAN / TileCoordinates.extent(tile.z());
    double step = span / size;
    double re0 = WORLD_MIN_RE + tile.x() * span;
    double im0 = WORLD_MIN_IM + tile.y() * span;
    BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
    for (int py = 0; py < size; py++)
      for (int px = 0; px < size; px++)
        image.setRGB(px, py, color(escapeTime(re0 + px * step, im0 + py * step)));
    return encode(image);
  }

  private int escapeTime(double cRe, double cIm)
  {
    double re = 0, im = 0;
    int n = 0;
    while (n < config.maxIterations() && re * re + im * im <= 4)
    {
      double t = re * re - im * im + cRe;
      im = 2 * re * im + cIm;
      re = t;
      n++;
    }
    return n;
  }

  private int color(int iterations)
  {
    if (iterations >= config.maxIterations())
      return 0;
    float hue = 0.6f + 10f * iterations / config.maxIterations();
    return java.awt.Color.HSBtoRGB(hue, 0.8f, 1f);
  }

  private static byte[] encode(BufferedImage image)
  {
    try (ByteArrayOutputStream out = new ByteArrayOutputStream())
    {
      ImageIO.write(image, "png", out);
      return out.toByteArray();
    }
    catch (IOException e)
    {
      throw new UncheckedIOException(e);
    }
  }
}
