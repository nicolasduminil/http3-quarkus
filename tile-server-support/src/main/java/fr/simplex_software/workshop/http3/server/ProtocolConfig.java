package fr.simplex_software.workshop.http3.server;

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;
import io.vertx.core.net.QuicClientAddressValidation;

import java.time.Duration;
import java.util.Optional;
import java.util.OptionalInt;

@ConfigMapping(prefix = "tiles")
public interface ProtocolConfig
{
  AltSvc altSvc();

  Quic quic();

  Optional<String> timingAllowOrigin();

  interface AltSvc
  {
    @WithDefault("true")
    boolean enabled();

    @WithDefault("1H")
    Duration maxAge();

    OptionalInt port();
  }

  interface Quic
  {
    @WithDefault("BASIC")
    QuicClientAddressValidation addressValidation();
  }
}
