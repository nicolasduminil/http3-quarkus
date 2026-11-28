#!/usr/bin/env bash
set -euo pipefail
dir="$(cd "$(dirname "$0")" && pwd)/certs"
password="${TLS_KEYSTORE_PASSWORD:-changeit}"
mkdir -p "$dir"
rm -f "$dir/tile-service.p12"
keytool -genkeypair -alias tile-service -keyalg EC -groupname secp256r1 -sigalg SHA256withECDSA \
  -validity 825 -dname "CN=tile-service" \
  -ext "SAN=dns:localhost,dns:tile-service,ip:127.0.0.1" \
  -storetype PKCS12 -keystore "$dir/tile-service.p12" \
  -storepass "$password" -keypass "$password"
chmod 644 "$dir/tile-service.p12"
