#!/usr/bin/env bash
set -euo pipefail
results="$(cd "${1:-$(dirname "$0")/results}" && pwd)"

docker run --rm -v "$results:/res" alpine:3.22 sh -c "
  apk add -q rsvg-convert font-dejavu &&
  for f in rtt rtt-resumed rtt-earlydata; do
    rsvg-convert -z 1.5 -b white /res/\$f.svg -o /res/\$f.png
  done && chown $(id -u):$(id -g) /res/*.png"
