# quarkus-http3-showcase

A tile map service that demonstrates the experimental `quarkus-http3` extension of Quarkus 4. The same HTTPS port serves HTTP/1.1 and HTTP/2 over TCP and HTTP/3 over QUIC on UDP, and a benchmark compares the three protocols under emulated network conditions.

## Modules

| Module | Content |
|---|---|
| `tile-common` | The Jakarta REST interface `TileApi`, shared by the service and the client, and the tile records |
| `tile-service` | The Quarkus application serving Mandelbrot tiles, a tile grid, a metadata endpoint and a demonstration page |
| `tile-client` | A Quarkus command line client fetching a page of 64 tiles over HTTP/1.1, HTTP/2 or HTTP/3 |
| `benchmark` | The h2load and curl image, the network emulation scripts and the benchmark results |

## Prerequisites

Java 25, Maven 3.9 and Docker with Docker Compose.

## Build and test

```bash
mvn install -Dquarkus.container-image.build=true
```

The build creates the image `simplex-software/tile-service:1.0.1` and runs the integration tests, which use the Quarkus test framework for the service and Testcontainers for the client.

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

## Configuration

| Property | Default | Effect |
|---|---|---|
| `tiles.quic.address-validation` | `BASIC` | QUIC client address validation: `BASIC` sends a Retry packet to every new client, `NONE` sends none |
| `tiles.alt-svc.enabled` | `true` | Adds the `Alt-Svc` header to HTTP/1.1 and HTTP/2 responses |
| `tiles.alt-svc.max-age` | `1H` | Lifetime of the `Alt-Svc` advertisement |
| `tiles.alt-svc.port` | port of the connection | Port advertised in the `Alt-Svc` header, for deployments that publish the service on another port |
| `tiles.cache-max-entries` | `4096` | Maximum number of rendered tiles kept in memory |
| `quarkus.http.limits.max-header-size` | `20K` | Request header limit, applied to HTTP/3 as well |

The project sets `quarkus.http3.alt-svc=false` and emits the `Alt-Svc` header itself, because the handler of the extension breaks HTTP/2 responses in Quarkus 4.0.1 (quarkusio/quarkus#58786).

## Run the benchmark

```bash
./benchmark/all.sh
```

The script starts the service with each QUIC address validation mode, applies the network profiles `lan`, `wan` (50 ms round trip time), `lossy` (1 % loss) and `degraded` (5 % loss), runs h2load and curl, and writes `benchmark/results/summary.md`, the CSV files and the charts. The single file Java program `benchmark/Report.java` computes these outputs from the raw CSV files, and `java benchmark/Report.java benchmark/results` runs it again on existing measurements. Groups whose samples all exceeded the curl time limit appear in the tables with their count of failed samples and are omitted from the charts. A complete run takes about two hours. The variables `PROFILES`, `PROTOCOLS`, `SCENARIOS`, `SAMPLES`, `ITERATIONS` and `REPEATS` reduce its scope.

## Deploy on Minikube

```bash
minikube start
kubectl create secret generic tile-tls \
  --from-file=tile-service.p12=benchmark/certs/tile-service.p12 \
  --from-literal=password=changeit
eval $(minikube docker-env)
mvn install -DskipTests -pl tile-service -am \
  -Dquarkus.container-image.build=true -Dquarkus.kubernetes.deploy=true
```

The Service publishes HTTP/1.1 and HTTP/2 on the port 30443 of the node over TCP, and HTTP/3 on the same port over UDP. The TCP and UDP ports of the Service come from `tile-service/src/main/kubernetes/minikube.yml`, because the manifest generator of Quarkus 4.0.1 retains a single port for each container port number. The property `tiles.alt-svc.port` (variable `TILES_ALT_SVC_PORT`, set to 30443 in the manifest) makes the `Alt-Svc` header advertise the published port instead of the port of the pod. Run `eval $(minikube docker-env -u)` before using the local Docker daemon again, then check HTTP/2 and HTTP/3:

```bash
curl -sk --http2 -D- -o /dev/null https://$(minikube ip):30443/tiles/3/2/1/meta
docker run --rm --network host simplex-software/tile-bench:1.0.1 \
  curl -sk --http3-only -D- -o /dev/null https://$(minikube ip):30443/tiles/3/2/1/meta
```
