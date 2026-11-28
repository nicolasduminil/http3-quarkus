#!/usr/bin/env bash
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
target="${TARGET:-tile-service:8443}"
profiles="${PROFILES:-lan wan lossy degraded}"
protocols="${PROTOCOLS:-h1 h2 h3}"
validation="${QUIC_ADDRESS_VALIDATION:-BASIC}"
scenarios="${SCENARIOS:-page-load throughput headers}"
iterations="${ITERATIONS:-10}"
repeats="${REPEATS:-3}"
throughput_requests="${THROUGHPUT_REQUESTS:-10000}"
header_requests="${HEADER_REQUESTS:-1000}"
run_timeout="${RUN_TIMEOUT:-300}"
inactivity="${INACTIVITY:-10s}"
raw="$here/results/raw"
csv="${RESULTS_CSV:-$here/results/results.csv}"
base="https://$target"
cookie="session=$(printf 'a%.0s' $(seq 1 80)); preferences=$(printf 'b%.0s' $(seq 1 60)); csrf=$(printf 'c%.0s' $(seq 1 40))"
header_args=(
  -H 'user-agent: Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0 Safari/537.36'
  -H 'accept: image/avif,image/webp,image/apng,image/*,*/*;q=0.8'
  -H "cookie: $cookie"
)

mkdir -p "$raw" "$(dirname "$csv")"
[ -s "$csv" ] || echo "scenario,profile,validation,protocol,variant,iteration,duration_ms,req_s,request_median_ms,request_p95_ms,connect_median_ms,connect_p95_ms,ttfb_median_ms,ttfb_p95_ms,header_bytes,header_savings_pct,packets_lost,smoothed_rtt_ms,failed" > "$csv"

trap '"$here/netem.sh" lan' EXIT

curl -sk "$base/tiles/grid?z=4&x=4&y=4&size=8" | jq -r --arg base "$base" '.tiles[] | $base + .' > "$raw/urls.txt"
[ "$(wc -l < "$raw/urls.txt")" -eq 64 ]

protocol_args() {
  case "$1" in
    h1) echo "--h1" ;;
    h2) echo "--alpn-list=h2" ;;
    h3) echo "--alpn-list=h3" ;;
  esac
}

record() {
  local scenario="$1" profile="$2" protocol="$3" variant="$4" iteration="$5" clients="$6"; shift 6
  local out="$raw/$scenario-$profile-$validation-$protocol-$variant-$iteration.json"
  if ! timeout "$run_timeout" h2load -N "$inactivity" "$@" --output-file="$out" > "$out.log" 2>&1; then
    echo "h2load failed: $scenario $profile $protocol $variant $iteration" >&2
    return 0
  fi
  jq -r --arg s "$scenario" --arg pr "$profile" --arg va "$validation" --arg pt "$protocol" --arg v "$variant" --argjson i "$iteration" --argjson c "$clients" '
    .measurements as $m | $m.performance as $p |
    def ms(x): if x == null then "" else (x * 1000 * 1000 | round / 1000) end;
    [ $s, $pr, $va, $pt, $v, $i,
      ms($m.duration), ($m.request_per_second * 100 | round / 100),
      ms($p.request.median), ms($p.request.p95),
      ms($p.connect.median), ms($p.connect.p95),
      ms($p.ttfb.median), ms($p.ttfb.p95),
      $m.traffic.headers,
      (if $m.traffic.headers_decompressed > 0 then (1 - $m.traffic.headers / $m.traffic.headers_decompressed) * 10000 | round / 100 else "" end),
      (if $p.packets_lost == null then "" else $p.packets_lost.mean * $c | round end),
      ms($p.smoothed_rtt.median),
      ($m.requests.failed + $m.requests.errored + $m.requests.timeout)
    ] | @csv' "$out" | sed 's/"//g' >> "$csv"
}

for profile in $profiles; do
  "$here/netem.sh" "$profile"
  for protocol in $protocols; do
    h2load -N "$inactivity" $(protocol_args "$protocol") -n "${WARMUP_REQUESTS:-2000}" -c 8 -m 10 -i "$raw/urls.txt" > /dev/null 2>&1 || true
  done

  for protocol in $protocols; do
    [[ " $scenarios " == *" page-load "* ]] || break
    pargs="$(protocol_args "$protocol")"
    if [ "$protocol" = h1 ]; then clients=6; streams=(); else clients=1; streams=(-m 64); fi
    for i in $(seq 1 "$iterations"); do
      record page-load "$profile" "$protocol" default "$i" "$clients" \
        "$pargs" -n 64 -c "$clients" "${streams[@]}" -i "$raw/urls.txt"
    done
  done

  for protocol in $protocols; do
    [[ " $scenarios " == *" throughput "* ]] || break
    pargs="$(protocol_args "$protocol")"
    if [ "$protocol" = h1 ]; then streams=(); else streams=(-m 10); fi
    for i in $(seq 1 "$repeats"); do
      record throughput "$profile" "$protocol" default "$i" 32 \
        "$pargs" -n "$throughput_requests" -c 32 "${streams[@]}" -i "$raw/urls.txt"
    done
  done

  for variant in h1:default h2:default h2:table0 h3:default; do
    [[ " $scenarios " == *" headers "* ]] || break
    protocol="${variant%%:*}"
    [[ " $protocols " == *" $protocol "* ]] || continue
    name="${variant#*:}"
    pargs="$(protocol_args "$protocol")"
    extra=()
    [ "$name" = table0 ] && extra=(--header-table-size=0)
    for i in $(seq 1 "$repeats"); do
      record headers-sequential "$profile" "$protocol" "$name" "$i" 1 \
        "$pargs" "${extra[@]}" -n "$header_requests" -c 1 -m 1 "${header_args[@]}" "$base/tiles/3/2/1/meta"
      if [ "$protocol" = h1 ]; then streams=(); else streams=(-m 64); fi
      record headers-concurrent "$profile" "$protocol" "$name" "$i" 1 \
        "$pargs" "${extra[@]}" -n "$header_requests" -c 1 "${streams[@]}" "${header_args[@]}" "$base/tiles/3/2/1/meta"
    done
  done
done
