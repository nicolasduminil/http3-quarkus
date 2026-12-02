# quarkus-http3-showcase

A tile map service that demonstrates the experimental `quarkus-http3` extension of Quarkus 4. The same HTTPS port serves HTTP/1.1 and HTTP/2 over TCP and HTTP/3 over QUIC on UDP, and a benchmark compares the three protocols under emulated network conditions.

## Maturity of the HTTP/3 support

The support of HTTP/3 in Quarkus 4.0.1 conforms to the specifications, but it has not yet reached the maturity that production use requires. This project establishes four reasons.

| Reason | Effect |
|---|---|
| Lost end of stream in quiche | Netty 4.2.20 and 4.2.21 bundle a quiche revision that discards a lost STREAM frame carrying only the FIN flag. On networks that lose packets, some HTTP/3 requests never complete. quiche has corrected the defect upstream in its commits `af8788e` and `1128f94`. |
| Defects of `quarkus-http3` 4.0.1 | The `ALTSVC` frame of the extension removes the header fields of HTTP/2 responses (quarkusio/quarkus#58786), the property `quarkus.http3.enabled=false` prevents the application from starting, and `quarkus.http.limits.max-header-size` applies to TCP only. The project works around the header field loss and the header size limit, and keeps HTTP/3 enabled to avoid the startup failure. |
| Disabled optimizations | Vert.x 5.2.3 disables the QPACK dynamic table and 0-RTT, and Quarkus exposes no setting for the QUIC address validation mode, whose default costs one round trip per new connection. |
| Experimental status | Quarkus declares the extension experimental, so its configuration and behaviour may change. |

## Modules

| Module | Content |
|---|---|
| `tile-common` | The Jakarta REST interface `TileApi`, shared by the service and the client, and the tile records |
| `tile-server-support` | Server-side support shared by `tile-service` and `tile-map`: the `Alt-Svc` and `X-Protocol` headers, the HTTP/3 server settings and the Problem Details mapping |
| `tile-service` | The Quarkus application serving Mandelbrot tiles, a tile grid, a metadata endpoint and a demonstration page |
| `tile-client` | A Quarkus command line client fetching a page of 64 tiles over HTTP/1.1, HTTP/2 or HTTP/3 |
| `tile-map` | A Qute and htmx application served over HTTP/3 that displays the map and the protocol that carried each tile |
| `tile-testing` | Test support shared by the modules: the `tile-service` container with its TCP and UDP ports |
| `benchmark` | The h2load and curl image, the network emulation scripts and the benchmark results |

## Prerequisites

Java 25, Maven 3.9 and Docker with Docker Compose. pandoc displays the benchmark summary in the terminal.

## Build and test

```bash
mvn install -Dquarkus.container-image.build=true
```

The build creates the images `simplex-software/tile-service:1.0.1` and `simplex-software/tile-map:1.0.1` and runs the integration tests, which use the Quarkus test framework for the services and Testcontainers for the client and the map. The test `MapBrowserTest` drives Firefox through Playwright: its first run downloads the Playwright browsers into `~/.cache/ms-playwright`, and on Linux Firefox needs the system libraries that `sudo npx playwright@1.65.1 install-deps firefox` installs.

## Run the service

In development mode Quarkus generates a self-signed certificate:

```bash
mvn -pl tile-service quarkus:dev
```

Open `https://localhost:8443/` and display the Protocol column of the network panel of the browser developer tools. The tiles show `h3` once the browser has received the `Alt-Svc` header of the first response.

With Docker Compose, generate the certificate first:

```bash
./benchmark/certs.sh
docker compose up -d tile-service
```

## Check the protocols

The benchmark image contains a curl build with HTTP/3 support:

```bash
docker compose run --rm bench curl -sk --http3-only -D - -o /dev/null \
  https://tile-service:8443/tiles/3/2/1.png
docker compose run --rm bench curl -sk --http2 -D - -o /dev/null \
  https://tile-service:8443/tiles/3/2/1.png
```

The `x-protocol` response header reports the protocol seen by the server, and the HTTP/2 response carries `alt-svc: h3=":8443"`.

The client fetches a page of tiles with the protocol given as argument:

```bash
java -Dtiles.url=https://localhost:8443 \
  -jar tile-client/target/quarkus-app/quarkus-run.jar h3
```

## Watch HTTP/3 in the browser

The module `tile-map` displays the map in a browser. It serves its page and its htmx updates over HTTP/3, and the browser loads the 64 tiles from `tile-service` over HTTP/3. Start both applications with the Compose profile `lab`:

```bash
TIMING_ALLOW_ORIGIN=https://localhost:8090 NETEM_SIDES=1 \
  docker compose --profile lab up -d
```

The variable `TIMING_ALLOW_ORIGIN` makes `tile-service` send the `Timing-Allow-Origin` header, which lets the page of `tile-map` read the protocol of each tile. The benchmark leaves it empty, so that the header bytes it measures stay unchanged. The variable `NETEM_SIDES=1` makes the netem sidecar apply the whole delay of a network profile to the packets that the servers send, because the browser on the host is not shaped, whereas the benchmark divides it between both sides.

1. Open `https://localhost:8443/tiles/0/0/0.png`, `https://localhost:9443/tiles/0/0/0.png` and `https://localhost:8090`, and accept the self-signed certificate on each of them. The browser presents no certificate prompt for images loaded from another origin, so each origin needs this step.
2. In Firefox, set `network.http.http3.disable_when_third_party_roots_found` to `false` in `about:config`. Firefox otherwise keeps HTTP/3 disabled for certificates that it does not trust by default. Chromium follows `Alt-Svc` only for certificates issued by a known authority, so it needs `--origin-to-force-quic-on=localhost:8090,localhost:8443` together with `--ignore-certificate-errors-spki-list=<hash>`, where the hash comes from `openssl pkcs12 -in benchmark/certs/tile-service.p12 -nokeys -passin pass:changeit | openssl x509 -pubkey -noout | openssl pkey -pubin -outform der | openssl dgst -sha256 -binary | base64`.
3. Reload the page. The first load uses HTTP/2 and receives the `Alt-Svc` advertisements of both origins, and the second load uses HTTP/3.

The page shows the protocol of the page itself and of the last htmx update, outlines each tile in green for h3, orange for h2 and grey for the browser cache, and counts the tiles by protocol. The buttons zoom and pan the map, and the address bar keeps the current viewport. A click on a tile makes `tile-map` fetch its metadata from `tile-service` with the Quarkus REST client over HTTP/3, and the panel beside the map shows the protocol and the duration of that request: the chain then runs from the browser to `tile-map` and from `tile-map` to `tile-service`, both over HTTP/3.

The page `https://localhost:8090/lab` compares both protocols side by side. The profile `lab` starts a second instance of `tile-service`, `tile-service-h2` on the port 9443, which advertises no HTTP/3 and shares the network of `tile-service`, so that the same emulated network shapes both origins. Each run fetches the 64 tiles from both origins at the same time and shows, for each origin, the protocols used, the setup time of a new connection, the total load time and a waterfall of the requests. The buttons `lan`, `wan`, `lossy` and `degraded` apply a network profile through the netem sidecar. A single run reflects a single draw of the emulated losses, so successive runs vary, and the benchmark remains the reference for measurements. With Docker, TCP connections end at the local port proxy of Docker before the emulated network, so a new HTTP/2 connection appears about one round trip faster than it is. Firefox reports a fixed allowance of 300 bytes for the header fields of each response, so the lab leaves header compression to the benchmark. On Minikube, the lab page explains that it needs the Compose profile.

## Configuration

| Property | Default | Effect |
|---|---|---|
| `tiles.quic.address-validation` | `BASIC` | QUIC client address validation: `BASIC` sends a Retry packet to every new client, `NONE` sends none |
| `tiles.alt-svc.enabled` | `true` | Adds the `Alt-Svc` header to HTTP/1.1 and HTTP/2 responses |
| `tiles.alt-svc.max-age` | `1H` | Lifetime of the `Alt-Svc` advertisement |
| `tiles.alt-svc.port` | port of the connection | Port advertised in the `Alt-Svc` header, for deployments that publish the service on another port |
| `tiles.timing-allow-origin` | none | Value of the `Timing-Allow-Origin` header, which lets a page of another origin read the protocol of each response |
| `tiles.map.service-url` | `https://localhost:8443` | `tile-map` only: URL of `tile-service` as seen by the browser |
| `tiles.map.meta-timeout` | `5S` | `tile-map` only: time limit of the metadata request that `tile-map` sends to `tile-service` over HTTP/3 |
| `tiles.map.h2-service-url` | none | `tile-map` only: URL of the origin that serves the tiles over HTTP/2 only, which enables the comparison lab |
| `tiles.map.netem-state` | none | `tile-map` only: directory watched by the netem sidecar, which enables the network profile buttons of the lab |
| `tiles.map.netem-timeout` | `10S` | `tile-map` only: time allowed to the sidecar to acknowledge a network profile |
| `quarkus.rest-client.tiles.url` | `https://localhost:8443` | `tile-map` only: URL of `tile-service` as seen by `tile-map` itself, `https://tile-service:8443` in Compose and Kubernetes |
| `tiles.cache-max-entries` | `4096` | Maximum number of rendered tiles kept in memory |
| `quarkus.http.limits.max-header-size` | `20K` | Request header limit, applied to HTTP/3 as well |

The project sets `quarkus.http3.alt-svc=false` and emits the `Alt-Svc` header itself, because the handler of the extension breaks HTTP/2 responses in Quarkus 4.0.1 (quarkusio/quarkus#58786).

## Run the benchmark

```bash
./benchmark/all.sh
```

The script starts the service with each QUIC address validation mode, applies the network profiles `lan`, `wan` (50 ms round trip time), `lossy` (1 % loss) and `degraded` (5 % loss), runs h2load and curl, and writes `benchmark/results/summary.md`, the CSV files and the charts. The single file Java program `benchmark/Report.java` computes these outputs from the raw CSV files, and `java benchmark/Report.java benchmark/results` runs it again on existing measurements. The script `benchmark/charts.sh` then converts the SVG charts into PNG images through a temporary Alpine container, and `all.sh` runs it after the report. Groups whose samples all exceeded the curl time limit appear in the tables with their count of failed samples and are omitted from the charts. A complete run takes about two hours. The variables `PROFILES`, `PROTOCOLS`, `SCENARIOS`, `SAMPLES`, `ITERATIONS` and `REPEATS` reduce its scope, and `RESULTS_DIR` sends the CSV files and the report of such a short run to a subdirectory of `benchmark/results`, so that the published measurements stay intact:

```bash
RESULTS_DIR=debug PROFILES=wan PROTOCOLS="h2 h3" SCENARIOS=page-load \
  ITERATIONS=2 REPEATS=1 SAMPLES=5 ./benchmark/all.sh
pandoc -f gfm -t plain --columns=200 benchmark/results/debug/summary.md
```

## Deploy on Minikube

```bash
minikube start
kubectl create secret generic tile-tls \
  --from-file=tile-service.p12=benchmark/certs/tile-service.p12 \
  --from-literal=password=changeit
eval $(minikube docker-env)
mvn install -DskipTests -pl tile-service -am \
  -Dquarkus.container-image.build=true -Dquarkus.kubernetes.deploy=true \
  -Dquarkus.kubernetes.env.vars.tiles-timing-allow-origin=https://$(minikube ip):30090
mvn install -DskipTests -pl tile-map \
  -Dquarkus.container-image.build=true -Dquarkus.kubernetes.deploy=true \
  -Dquarkus.kubernetes.env.vars.tiles-map-service-url=https://$(minikube ip):30443
```

The `tile-map` Service publishes its page on the port 30090 of the node over TCP and UDP, and its manifest sets `TILES_ALT_SVC_PORT` to 30090. Both commands receive the address of the node, because each application refers to the other through it.

The Service publishes HTTP/1.1 and HTTP/2 on the port 30443 of the node over TCP, and HTTP/3 on the same port over UDP. The TCP and UDP ports of the Service come from `tile-service/src/main/kubernetes/minikube.yml`, because the manifest generator of Quarkus 4.0.1 retains a single port for each container port number. The property `tiles.alt-svc.port` (variable `TILES_ALT_SVC_PORT`, set to 30443 in the manifest) makes the `Alt-Svc` header advertise the published port instead of the port of the pod. Run `eval $(minikube docker-env -u)` before using the local Docker daemon again, then check HTTP/2 and HTTP/3:

```bash
curl -sk --http2 -D- -o /dev/null https://$(minikube ip):30443/tiles/3/2/1/meta
docker run --rm --network host simplex-software/tile-bench:1.0.1 \
  curl -sk --http3-only -D- -o /dev/null https://$(minikube ip):30443/tiles/3/2/1/meta
```
