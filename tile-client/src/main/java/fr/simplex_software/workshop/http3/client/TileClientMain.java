package fr.simplex_software.workshop.http3.client;

import io.quarkus.runtime.QuarkusApplication;
import io.quarkus.runtime.annotations.QuarkusMain;

@QuarkusMain
public class TileClientMain implements QuarkusApplication
{
  private final TileFetcher fetcher;

  public TileClientMain(TileFetcher fetcher)
  {
    this.fetcher = fetcher;
  }

  @Override
  public int run(String... args) throws Exception
  {
    if (args.length != 1 && args.length != 4)
    {
      System.err.println("usage: <h1|h2|h3> [z x y]");
      return 2;
    }
    try
    {
      int[] origin = args.length == 4
        ? new int[]{Integer.parseInt(args[1]), Integer.parseInt(args[2]), Integer.parseInt(args[3])}
        : new int[]{4, 4, 4};
      System.out.println(fetcher.fetch(args[0], origin[0], origin[1], origin[2], 8).report());
      return 0;
    }
    catch (RuntimeException e)
    {
      System.err.println("failed: %s".formatted(e));
      return 1;
    }
  }
}
