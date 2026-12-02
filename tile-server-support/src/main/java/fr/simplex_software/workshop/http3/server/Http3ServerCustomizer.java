package fr.simplex_software.workshop.http3.server;

import io.quarkus.arc.Unremovable;
import io.quarkus.runtime.configuration.MemorySize;
import io.quarkus.vertx.http.HttpServerConfigCustomizer;
import io.vertx.core.http.Http3ServerConfig;
import io.vertx.core.http.Http3Settings;
import io.vertx.core.http.HttpServerConfig;
import io.vertx.core.net.ServerSSLOptions;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.util.Objects;

@ApplicationScoped
@Unremovable
public class Http3ServerCustomizer implements HttpServerConfigCustomizer
{
  private final ProtocolConfig config;
  private final MemorySize maxHeaderSize;

  public Http3ServerCustomizer(ProtocolConfig config,
                               @ConfigProperty(name = "quarkus.http.limits.max-header-size") MemorySize maxHeaderSize)
  {
    this.config = config;
    this.maxHeaderSize = maxHeaderSize;
  }

  @Override
  public void customizeHttpsServer(HttpServerConfig server, ServerSSLOptions sslOptions)
  {
    server.getQuicConfig().setClientAddressValidation(config.quic().addressValidation());
    Http3ServerConfig http3 = Objects.requireNonNullElseGet(server.getHttp3Config(), Http3ServerConfig::new);
    Http3Settings settings = Objects.requireNonNullElseGet(http3.getInitialSettings(), Http3Settings::new);
    server.setHttp3Config(http3.setInitialSettings(settings.setMaxFieldSectionSize(maxHeaderSize.asLongValue())));
  }
}
