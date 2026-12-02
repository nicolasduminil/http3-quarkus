#!/usr/bin/env bash
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
root="$(dirname "$here")"
cd "$root"

subdir="${RESULTS_DIR:+/$RESULTS_DIR}"
outputs=(-e "RESULTS_CSV=/benchmark/results$subdir/results.csv" -e "RTT_OUT=/benchmark/results$subdir/rtt-raw.csv")

[ -f "$here/certs/tile-service.p12" ] || "$here/certs.sh"

trap 'docker compose --profile bench down' EXIT

export QUIC_ADDRESS_VALIDATION=BASIC
docker compose up -d --wait --force-recreate tile-service netem
docker compose run --rm "${outputs[@]}" bench ./run.sh
docker compose run --rm "${outputs[@]}" bench ./rtt.sh

export QUIC_ADDRESS_VALIDATION=NONE
docker compose up -d --wait --force-recreate tile-service netem
docker compose run --rm "${outputs[@]}" -e PROTOCOLS=h3 -e SCENARIOS=page-load bench ./run.sh
docker compose run --rm "${outputs[@]}" -e PROTOCOLS=h3 bench ./rtt.sh

docker compose run --rm bench chown -R "$(id -u):$(id -g)" /benchmark/results
docker compose --profile bench down
trap - EXIT
java "$here/Report.java" "$here/results$subdir"
"$here/charts.sh" "$here/results$subdir"
