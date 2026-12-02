package fr.simplex_software.workshop.http3.map;

import jakarta.ws.rs.BadRequestException;

import java.util.Arrays;
import java.util.Locale;

public enum NetworkProfile
{
  LAN("no added delay or loss"),
  WAN("50 ms round trip time"),
  LOSSY("50 ms round trip time, 1 % loss"),
  DEGRADED("50 ms round trip time, 5 % loss");

  private final String description;

  NetworkProfile(String description)
  {
    this.description = description;
  }

  public String id()
  {
    return name().toLowerCase(Locale.ROOT);
  }

  public String description()
  {
    return description;
  }

  public static NetworkProfile of(String id)
  {
    return Arrays.stream(values()).filter(p -> p.id().equals(id)).findFirst()
      .orElseThrow(() -> new BadRequestException("Unknown network profile '%s'".formatted(id)));
  }
}
