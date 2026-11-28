#!/usr/bin/env bash
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
target="${TARGET:-tile-service:8443}"
samples="${SAMPLES:-50}"
max_time="${MAX_TIME:-20}"
profiles="${PROFILES:-lan wan lossy degraded}"
protocols="${PROTOCOLS:-h1 h2 h3}"
validation="${QUIC_ADDRESS_VALIDATION:-BASIC}"
out="${RTT_OUT:-$here/results/rtt-raw.csv}"
url="https://$target/tiles/3/2/1.png"
host="${target%%:*}"
port="${target##*:}"
address="$(getent hosts "$host" | awk '{print $1; exit}')"
resolve=(--resolve "$host:$port:$address")
sessions="$(mktemp -d)"
fmt='%{time_connect},%{time_appconnect},%{time_pretransfer},%{time_starttransfer},%{time_total},%{http_version},%{tls_earlydata}\n'

mkdir -p "$(dirname "$out")"
[ -s "$out" ] || echo "profile,validation,protocol,mode,sample,time_connect,time_appconnect,time_pretransfer,time_starttransfer,time_total,http_version,tls_earlydata,exit_code" > "$out"

for profile in $profiles; do
  "$here/netem.sh" "$profile"
  curl -sk --max-time "$max_time" "${resolve[@]}" -o /dev/null "$url" || true
  for entry in h1:--http1.1 h2:--http2 h3:--http3-only; do
    protocol="${entry%%:*}"
    [[ " $protocols " == *" $protocol "* ]] || continue
    flag="${entry#*:}"
    for mode in cold resumed earlydata; do
      file="$sessions/$profile-$protocol-$mode"
      extra=()
      case "$mode" in
        resumed) extra=(--ssl-sessions "$file") ;;
        earlydata) extra=(--ssl-sessions "$file" --tls-earlydata) ;;
      esac
      if [ "$mode" != cold ]; then
        curl -sk --max-time "$max_time" "$flag" "${resolve[@]}" --ssl-sessions "$file" -o /dev/null "$url" || true
      fi
      for i in $(seq 1 "$samples"); do
        row="$(curl -sk --max-time "$max_time" "$flag" "${resolve[@]}" "${extra[@]}" -o /dev/null -w "$fmt" "$url")" \
          && code=0 || code=$?
        echo "$profile,$validation,$protocol,$mode,$i,$row,$code" >> "$out"
      done
    done
  done
done
rm -rf "$sessions"
"$here/netem.sh" lan
