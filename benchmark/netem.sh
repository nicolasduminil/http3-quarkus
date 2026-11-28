#!/usr/bin/env bash
set -euo pipefail
iface="${NETEM_IFACE:-eth0}"
state="${NETEM_STATE:-/benchmark/results/.netem}"

apply() {
  local rtt loss delay
  case "$1" in
    lan) rtt=0; loss=0 ;;
    wan) rtt=50; loss=0 ;;
    lossy) rtt=50; loss=1 ;;
    degraded) rtt=50; loss=5 ;;
    *) echo "unknown profile: $1" >&2; exit 1 ;;
  esac
  delay=$(awk -v r="$rtt" -v s="${NETEM_SIDES:-2}" 'BEGIN { printf "%g", r / s }')
  tc qdisc replace dev "$iface" root netem delay "${delay}ms" loss "${loss}%" limit 10000
}

case "${1:?usage: netem.sh lan|wan|lossy|degraded|--watch}" in
  --watch)
    mkdir -p "$state"
    chmod 0777 "$state"
    while true; do
      if [ -f "$state/request" ] && [ "$(cat "$state/request")" != "$(cat "$state/applied" 2>/dev/null || true)" ]; then
        profile="$(cat "$state/request")"
        apply "$profile"
        echo "$profile" > "$state/applied"
      fi
      sleep 0.2
    done
    ;;
  *)
    apply "$1"
    if [ "${NETEM_SYNC:-0}" = 1 ]; then
      mkdir -p "$state"
      rm -f "$state/applied"
      echo "$1" > "$state/request"
      for _ in $(seq 1 100); do
        [ "$(cat "$state/applied" 2>/dev/null || true)" = "$1" ] && exit 0
        sleep 0.1
      done
      echo "netem sidecar did not acknowledge profile $1" >&2
      exit 1
    fi
    ;;
esac
