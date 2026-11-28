# Benchmark summary
## Handshake RTTs

Median of the successful curl samples, the failed ones having exceeded the curl time limit. RTT units are milliseconds divided by the profile RTT (not defined for `lan`).

| profile | protocol | mode | n | failed | connect ms | appconnect ms | first byte ms | appconnect RTT | first byte RTT | tls_earlydata |
|---|---|---|---|---|---|---|---|---|---|---|
| lan | h1 | cold | 50 | 0 | 0.1 | 3.3 | 3.6 |  |  | 0 |
| lan | h1 | resumed | 50 | 0 | 0.1 | 2.5 | 2.8 |  |  | 0 |
| lan | h1 | earlydata | 50 | 0 | 0.1 | 2.5 | 2.8 |  |  | 0 |
| lan | h2 | cold | 50 | 0 | 0.1 | 2.7 | 3.2 |  |  | 0 |
| lan | h2 | resumed | 50 | 0 | 0.1 | 2.7 | 3.2 |  |  | 0 |
| lan | h2 | earlydata | 50 | 0 | 0.1 | 2.5 | 2.9 |  |  | 0 |
| lan | h3-basic | cold | 50 | 0 | 1.2 | 3.1 | 3.9 |  |  | 0 |
| lan | h3-basic | resumed | 50 | 0 | 1.5 | 2.9 | 3.5 |  |  | 0 |
| lan | h3-basic | earlydata | 50 | 0 | 1.3 | 2.4 | 3.0 |  |  | 0 |
| lan | h3-none | cold | 50 | 0 | 2.1 | 2.8 | 3.7 |  |  | 0 |
| lan | h3-none | resumed | 50 | 0 | 2.2 | 2.6 | 3.3 |  |  | 0 |
| lan | h3-none | earlydata | 50 | 0 | 2.5 | 2.9 | 3.7 |  |  | 0 |
| wan | h1 | cold | 50 | 0 | 50.5 | 108.1 | 159.0 | 2.16 | 3.18 | 0 |
| wan | h1 | resumed | 50 | 0 | 50.5 | 107.5 | 158.5 | 2.15 | 3.17 | 0 |
| wan | h1 | earlydata | 50 | 0 | 50.5 | 107.4 | 158.4 | 2.15 | 3.17 | 0 |
| wan | h2 | cold | 50 | 0 | 50.5 | 108.1 | 159.3 | 2.16 | 3.19 | 0 |
| wan | h2 | resumed | 50 | 0 | 50.5 | 107.2 | 158.5 | 2.14 | 3.17 | 0 |
| wan | h2 | earlydata | 50 | 0 | 50.4 | 107.1 | 158.4 | 2.14 | 3.17 | 0 |
| wan | h3-basic | cold | 50 | 0 | 52.7 | 106.6 | 159.0 | 2.13 | 3.18 | 0 |
| wan | h3-basic | resumed | 50 | 0 | 53.6 | 106.6 | 158.4 | 2.13 | 3.17 | 0 |
| wan | h3-basic | earlydata | 50 | 0 | 53.9 | 107.4 | 159.3 | 2.15 | 3.19 | 0 |
| wan | h3-none | cold | 50 | 0 | 54.7 | 56.7 | 109.0 | 1.13 | 2.18 | 0 |
| wan | h3-none | resumed | 50 | 0 | 55.6 | 56.9 | 109.0 | 1.14 | 2.18 | 0 |
| wan | h3-none | earlydata | 50 | 0 | 55.7 | 57.0 | 109.1 | 1.14 | 2.18 | 0 |
| lossy | h1 | cold | 50 | 0 | 50.4 | 113.0 | 168.7 | 2.26 | 3.37 | 0 |
| lossy | h1 | resumed | 50 | 0 | 50.4 | 109.5 | 164.0 | 2.19 | 3.28 | 0 |
| lossy | h1 | earlydata | 50 | 0 | 50.5 | 108.9 | 162.8 | 2.18 | 3.26 | 0 |
| lossy | h2 | cold | 50 | 0 | 50.5 | 109.3 | 164.0 | 2.19 | 3.28 | 0 |
| lossy | h2 | resumed | 50 | 0 | 50.5 | 108.3 | 162.4 | 2.17 | 3.25 | 0 |
| lossy | h2 | earlydata | 50 | 0 | 50.5 | 108.1 | 161.9 | 2.16 | 3.24 | 0 |
| lossy | h3-basic | cold | 49 | 1 | 53.1 | 108.4 | 162.8 | 2.17 | 3.26 | 0 |
| lossy | h3-basic | resumed | 50 | 0 | 53.7 | 107.8 | 161.6 | 2.16 | 3.23 | 0 |
| lossy | h3-basic | earlydata | 50 | 0 | 54.0 | 108.2 | 161.5 | 2.16 | 3.23 | 0 |
| lossy | h3-none | cold | 50 | 0 | 54.5 | 56.5 | 108.8 | 1.13 | 2.18 | 0 |
| lossy | h3-none | resumed | 50 | 0 | 55.5 | 56.7 | 108.8 | 1.13 | 2.18 | 0 |
| lossy | h3-none | earlydata | 48 | 2 | 55.5 | 56.9 | 108.8 | 1.14 | 2.18 | 0 |
| degraded | h1 | cold | 50 | 0 | 50.5 | 109.1 | 162.3 | 2.18 | 3.25 | 0 |
| degraded | h1 | resumed | 50 | 0 | 50.5 | 108.0 | 161.0 | 2.16 | 3.22 | 0 |
| degraded | h1 | earlydata | 50 | 0 | 50.5 | 108.0 | 160.6 | 2.16 | 3.21 | 0 |
| degraded | h2 | cold | 50 | 0 | 50.5 | 108.7 | 162.1 | 2.17 | 3.24 | 0 |
| degraded | h2 | resumed | 50 | 0 | 50.5 | 107.8 | 161.5 | 2.16 | 3.23 | 0 |
| degraded | h2 | earlydata | 50 | 0 | 50.5 | 107.8 | 160.6 | 2.16 | 3.21 | 0 |
| degraded | h3-basic | cold | 47 | 3 | 52.9 | 107.8 | 161.3 | 2.16 | 3.23 | 0 |
| degraded | h3-basic | resumed | 46 | 4 | 53.4 | 108.1 | 161.5 | 2.16 | 3.23 | 0 |
| degraded | h3-basic | earlydata | 48 | 2 | 53.8 | 107.7 | 160.9 | 2.15 | 3.22 | 0 |
| degraded | h3-none | cold | 49 | 1 | 54.4 | 56.4 | 108.7 | 1.13 | 2.17 | 0 |
| degraded | h3-none | resumed | 46 | 4 | 55.5 | 56.8 | 109.3 | 1.14 | 2.19 | 0 |
| degraded | h3-none | earlydata | 46 | 4 | 55.6 | 56.9 | 109.3 | 1.14 | 2.19 | 0 |

## Page load (64 tiles)

Wall-clock time of one 64-tile page load over a fresh connection set, median and p95 over the iterations without failed requests.

| profile | protocol | runs | runs with failures | duration median ms | duration p95 ms | request p95 median ms |
|---|---|---|---|---|---|---|
| lan | h1 | 10 | 0 | 36.2 | 49.4 | 4.3 |
| lan | h2 | 10 | 0 | 33.2 | 41.0 | 22.4 |
| lan | h3-basic | 10 | 0 | 36.9 | 75.7 | 30.0 |
| lan | h3-none | 10 | 0 | 12.0 | 16.7 | 9.4 |
| wan | h1 | 10 | 0 | 717.6 | 722.1 | 101.0 |
| wan | h2 | 10 | 0 | 408.9 | 413.4 | 302.5 |
| wan | h3-basic | 10 | 0 | 418.0 | 479.2 | 311.6 |
| wan | h3-none | 10 | 0 | 371.9 | 423.7 | 315.1 |
| lossy | h1 | 10 | 0 | 1022.5 | 1752.2 | 101.0 |
| lossy | h2 | 10 | 0 | 486.8 | 2060.6 | 379.7 |
| lossy | h3-basic | 10 | 2 | 826.7 | 1788.7 | 718.0 |
| lossy | h3-none | 10 | 0 | 803.6 | 1692.6 | 722.5 |
| degraded | h1 | 10 | 0 | 2081.8 | 3865.3 | 305.7 |
| degraded | h2 | 10 | 0 | 1255.8 | 3516.5 | 681.4 |
| degraded | h3-basic | 10 | 3 | 3490.5 | 4239.3 | 3132.9 |
| degraded | h3-none | 10 | 1 | 3587.4 | 6091.4 | 3422.6 |

## Throughput (32 clients)

Median over the runs without failed requests.

| profile | protocol | runs | runs with failures | req/s median |
|---|---|---|---|---|
| lan | h1 | 3 | 0 | 5067.5 |
| lan | h2 | 3 | 0 | 8318.0 |
| lan | h3-basic | 3 | 2 | 10380.9 |
| wan | h1 | 3 | 0 | 618.3 |
| wan | h2 | 3 | 0 | 5454.0 |
| wan | h3-basic | 3 | 0 | 5303.5 |
| lossy | h1 | 3 | 0 | 435.3 |
| lossy | h2 | 3 | 0 | 1527.2 |
| lossy | h3-basic | 3 | 3 |  |
| degraded | h1 | 3 | 0 | 233.9 |
| degraded | h2 | 3 | 0 | 600.2 |
| degraded | h3-basic | 3 | 3 |  |

## Header compression (`/meta`, 1 connection)

Response and request header bytes on the wire as reported by h2load; savings are relative to the decompressed size.

| scenario | profile | protocol | variant | runs | header bytes | savings % |
|---|---|---|---|---|---|---|
| headers-concurrent | lan | h1 | default | 3 | 789000 | 0.00 |
| headers-concurrent | lan | h2 | default | 3 | 16697 | 97.91 |
| headers-concurrent | lan | h2 | table0 | 3 | 721001 | 9.54 |
| headers-concurrent | lan | h3-basic | default | 3 | 471000 | 38.91 |
| headers-concurrent | wan | h1 | default | 3 | 789000 | 0.00 |
| headers-concurrent | wan | h2 | default | 3 | 16697 | 97.91 |
| headers-concurrent | wan | h2 | table0 | 3 | 721001 | 9.54 |
| headers-concurrent | wan | h3-basic | default | 3 | 471000 | 38.91 |
| headers-concurrent | lossy | h1 | default | 3 | 789000 | 0.00 |
| headers-concurrent | lossy | h2 | default | 3 | 16697 | 97.91 |
| headers-concurrent | lossy | h2 | table0 | 3 | 721001 | 9.54 |
| headers-concurrent | lossy | h3-basic | default | 3 | 471000 | 38.91 |
| headers-concurrent | degraded | h1 | default | 3 | 789000 | 0.00 |
| headers-concurrent | degraded | h2 | default | 3 | 16697 | 97.91 |
| headers-concurrent | degraded | h2 | table0 | 3 | 721001 | 9.54 |
| headers-concurrent | degraded | h3-basic | default | 3 | 471000 | 38.91 |
| headers-sequential | lan | h1 | default | 3 | 789000 | 0.00 |
| headers-sequential | lan | h2 | default | 3 | 16697 | 97.91 |
| headers-sequential | lan | h2 | table0 | 3 | 721001 | 9.54 |
| headers-sequential | lan | h3-basic | default | 3 | 471000 | 38.91 |
| headers-sequential | wan | h1 | default | 3 | 789000 | 0.00 |
| headers-sequential | wan | h2 | default | 3 | 16697 | 97.91 |
| headers-sequential | wan | h2 | table0 | 3 | 721001 | 9.54 |
| headers-sequential | wan | h3-basic | default | 3 | 471000 | 38.91 |
| headers-sequential | lossy | h1 | default | 3 | 789000 | 0.00 |
| headers-sequential | lossy | h2 | default | 3 | 16697 | 97.91 |
| headers-sequential | lossy | h2 | table0 | 3 | 721001 | 9.54 |
| headers-sequential | lossy | h3-basic | default | 3 | 9420 | 38.91 |
| headers-sequential | degraded | h1 | default | 3 | 789000 | 0.00 |
| headers-sequential | degraded | h2 | default | 3 | 16697 | 97.91 |
| headers-sequential | degraded | h2 | table0 | 3 | 721001 | 9.54 |
| headers-sequential | degraded | h3-basic | default | 3 | 4239 | 38.91 |
