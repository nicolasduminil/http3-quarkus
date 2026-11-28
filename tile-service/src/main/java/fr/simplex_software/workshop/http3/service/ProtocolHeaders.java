package fr.simplex_software.workshop.http3.service;

import fr.simplex_software.workshop.http3.common.TileApi;
import io.quarkus.vertx.http.runtime.filters.Filters;
import io.vertx.core.http.HttpServerRequest;
import io.vertx.core.http.HttpVersion;
import io.vertx.ext.web.RoutingContext;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;

@ApplicationScoped
public class ProtocolHeaders {

  public static final String ALT_SVC = "Alt-Svc";

  private final TileConfig config;

  public ProtocolHeaders(TileConfig config) {
    this.config = config;
  }

  void register(@Observes Filters filters) {
    filters.register(rc -> {
      rc.addHeadersEndHandler(v -> decorate(rc));
      rc.next();
    }, 100);
  }

  private void decorate(RoutingContext rc) {
    HttpServerRequest request = rc.request();
    rc.response().headers().set(TileApi.X_PROTOCOL, label(request.version()));
    if (config.altSvc().enabled() && request.isSSL() && request.version() != HttpVersion.HTTP_3)
      rc.response().headers().set(ALT_SVC, "h3=\":%d\"; ma=%d"
        .formatted(config.altSvc().port().orElseGet(() -> request.localAddress().port()),
          config.altSvc().maxAge().toSeconds()));
  }

  private static String label(HttpVersion version) {
    return switch (version) {
      case HTTP_1_0 -> "HTTP/1.0";
      case HTTP_1_1 -> "HTTP/1.1";
      case HTTP_2 -> "HTTP/2";
      case HTTP_3 -> "HTTP/3";
    };
  }
}
