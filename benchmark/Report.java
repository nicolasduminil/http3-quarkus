static final Map<String, Integer> PROFILE_RTT_MS = ordered(List.of(Map.entry("lan", 0), Map.entry("wan", 50),
        Map.entry("lossy", 50), Map.entry("degraded", 50)));
static final List<String> PROFILES = List.copyOf(PROFILE_RTT_MS.keySet());
static final List<String> PROTOCOLS = List.of("h1", "h2", "h3-basic", "h3-none", "h3-crypto");
static final List<String> MODES = List.of("cold", "resumed", "earlydata");
static final List<Phase> PHASES = List.of(new Phase("connect", "time_connect"),
        new Phase("appconnect", "time_appconnect"), new Phase("pretransfer", "time_pretransfer"),
        new Phase("starttransfer", "time_starttransfer"), new Phase("total", "time_total"));
static final Map<String, String> COLORS = Map.of("connect", "#4e79a7", "appconnect", "#f28e2b",
        "firstbyte", "#59a14f");

record Phase(String name, String column) {
}

record Aggregate(String profile, String protocol, String mode, int samples, int failed, String httpVersion,
                 String tlsEarlydata, Map<String, Double> values) {
    double value(String key) {
        return values.get(key);
    }
}

record Key(String scenario, String profile, String protocol, String variant) {
}

void main(String[] args) throws IOException {
    Path results = Path.of(args.length > 0 ? args[0] : "benchmark/results");
    List<Aggregate> aggregated = aggregateRtt(read(results, "rtt-raw.csv"));
    writeRttCsv(results, aggregated);
    Files.writeString(results.resolve("summary.md"), summary(aggregated, read(results, "results.csv")));
    for (String mode : MODES) {
        String svg = chart(aggregated, mode);
        if (svg != null) {
            Files.writeString(results.resolve(mode.equals("cold") ? "rtt.svg" : "rtt-%s.svg".formatted(mode)), svg);
        }
    }
}

static <V> Map<String, V> ordered(List<Map.Entry<String, V>> entries) {
    Map<String, V> map = new LinkedHashMap<>();
    entries.forEach(e -> map.put(e.getKey(), e.getValue()));
    return Collections.unmodifiableMap(map);
}

static List<Map<String, String>> read(Path results, String name) throws IOException {
    Path path = results.resolve(name);
    if (Files.notExists(path) || Files.size(path) == 0) {
        return List.of();
    }
    List<String> lines = Files.readAllLines(path);
    String[] header = lines.getFirst().split(",", -1);
    List<Map<String, String>> series = new ArrayList<>();
    for (String line : lines.subList(1, lines.size())) {
        if (line.isBlank()) {
            continue;
        }
        String[] cells = line.split(",", -1);
        Map<String, String> row = new HashMap<>();
        for (int i = 0; i < header.length; i++) {
            row.put(header[i], i < cells.length ? cells[i] : "");
        }
        String validation = row.getOrDefault("validation", "BASIC");
        if (row.get("protocol").equals("h3")) {
            row.put("protocol", "h3-%s".formatted(validation.toLowerCase(Locale.ROOT)));
        } else if (!validation.equals("BASIC")) {
            continue;
        }
        series.add(row);
    }
    return series;
}

static double median(List<Double> values) {
    if (values.isEmpty()) {
        return Double.NaN;
    }
    List<Double> ordered = values.stream().sorted().toList();
    int middle = ordered.size() / 2;
    return ordered.size() % 2 == 1 ? ordered.get(middle) : (ordered.get(middle - 1) + ordered.get(middle)) / 2;
}

static double p95(List<Double> values) {
    if (values.isEmpty()) {
        return Double.NaN;
    }
    List<Double> ordered = values.stream().sorted().toList();
    return ordered.get(Math.max((int) Math.ceil(0.95 * ordered.size()) - 1, 0));
}

static Double number(String text) {
    return text == null || text.isEmpty() ? null : Double.valueOf(text);
}

static boolean nonZero(String text) {
    Double value = number(text);
    return value != null && value != 0;
}

static String fmt(Double value, int digits) {
    return value == null || value.isNaN() ? ""
            : new BigDecimal(value).setScale(digits, RoundingMode.HALF_EVEN).toPlainString();
}

static String fmt(Double value) {
    return fmt(value, 1);
}

static Double rttUnits(double ms, String profile) {
    int rtt = PROFILE_RTT_MS.get(profile);
    return rtt == 0 ? null : ms / rtt;
}

static String distinct(List<Map<String, String>> items, String column) {
    return items.stream().map(i -> i.get(column)).distinct().sorted().collect(Collectors.joining("|"));
}

static List<Aggregate> aggregateRtt(List<Map<String, String>> rows) {
    Map<List<String>, List<Map<String, String>>> groups = rows.stream().collect(Collectors.groupingBy(
            r -> List.of(r.get("profile"), r.get("protocol"), r.get("mode")), LinkedHashMap::new, Collectors.toList()));
    List<Aggregate> result = new ArrayList<>();
    groups.forEach((key, all) -> {
        Map<Boolean, List<Map<String, String>>> split = all.stream().collect(Collectors.partitioningBy(
                i -> !Set.of("0", "").contains(i.getOrDefault("exit_code", "0"))));
        List<Map<String, String>> items = split.get(false);
        String profile = key.get(0);
        Map<String, Double> values = new HashMap<>();
        for (Phase phase : PHASES) {
            List<Double> ms = items.stream().map(i -> Double.parseDouble(i.get(phase.column())) * 1000).toList();
            double median = median(ms);
            double p95 = p95(ms);
            values.put("%s_median_ms".formatted(phase.name()), median);
            values.put("%s_p95_ms".formatted(phase.name()), p95);
            values.put("%s_median_rtt".formatted(phase.name()), rttUnits(median, profile));
            values.put("%s_p95_rtt".formatted(phase.name()), rttUnits(p95, profile));
        }
        result.add(new Aggregate(profile, key.get(1), key.get(2), items.size(), split.get(true).size(),
                distinct(items, "http_version"), distinct(items, "tls_earlydata"), values));
    });
    result.sort(Comparator.<Aggregate>comparingInt(r -> PROFILES.indexOf(r.profile()))
            .thenComparingInt(r -> PROTOCOLS.indexOf(r.protocol()))
            .thenComparingInt(r -> MODES.indexOf(r.mode())));
    return result;
}

static void writeRttCsv(Path results, List<Aggregate> aggregated) throws IOException {
    List<String> metrics = new ArrayList<>();
    for (Phase phase : PHASES) {
        for (String unit : List.of("ms", "rtt")) {
            for (String stat : List.of("median", "p95")) {
                metrics.add("%s_%s_%s".formatted(phase.name(), stat, unit));
            }
        }
    }
    List<String> lines = new ArrayList<>();
    lines.add("profile,protocol,mode,samples,failed,http_version,tls_earlydata,%s".formatted(String.join(",", metrics)));
    for (Aggregate r : aggregated) {
        List<String> cells = new ArrayList<>(List.of(r.profile(), r.protocol(), r.mode(),
                String.valueOf(r.samples()), String.valueOf(r.failed()), r.httpVersion(), r.tlsEarlydata()));
        metrics.forEach(m -> cells.add(fmt(r.values().get(m), 3)));
        lines.add(String.join(",", cells));
    }
    Files.write(results.resolve("rtt.csv"), lines);
}

static String table(List<String> headers, List<List<Object>> rows) {
    List<String> lines = new ArrayList<>();
    lines.add("| %s |".formatted(String.join(" | ", headers)));
    lines.add("|%s|".formatted(headers.stream().map(h -> "---").collect(Collectors.joining("|"))));
    rows.forEach(row -> lines.add("| %s |".formatted(row.stream().map(String::valueOf).collect(Collectors.joining(" | ")))));
    return String.join("\n", lines);
}

static Key key(Map<String, String> row) {
    return new Key(row.get("scenario"), row.get("profile"), row.get("protocol"), row.get("variant"));
}

static Map<Key, List<Double>> grouped(List<Map<String, String>> rows, Set<String> scenarios, String value,
                                      boolean clean) {
    Map<Key, List<Double>> groups = new HashMap<>();
    for (Map<String, String> row : rows) {
        Double number = number(row.get(value));
        if (scenarios.contains(row.get("scenario")) && number != null && !(clean && nonZero(row.get("failed")))) {
            groups.computeIfAbsent(key(row), k -> new ArrayList<>()).add(number);
        }
    }
    return groups;
}

static Map<Key, int[]> failedRuns(List<Map<String, String>> rows, Set<String> scenarios) {
    Map<Key, int[]> groups = new HashMap<>();
    for (Map<String, String> row : rows) {
        if (scenarios.contains(row.get("scenario"))) {
            int[] counts = groups.computeIfAbsent(key(row), k -> new int[2]);
            counts[0]++;
            counts[1] += nonZero(row.get("failed")) ? 1 : 0;
        }
    }
    return groups;
}

static int rank(List<String> order, String value) {
    int index = order.indexOf(value);
    return index < 0 ? order.size() : index;
}

static final Comparator<Key> ORDER = Comparator.<Key>comparingInt(k -> rank(PROFILES, k.profile()))
        .thenComparingInt(k -> rank(PROTOCOLS, k.protocol())).thenComparing(Key::variant);

static List<Key> measured(Map<Key, ?> groups, String scenario) {
    return groups.keySet().stream().filter(k -> k.scenario().equals(scenario)).sorted(ORDER).toList();
}

static List<Map.Entry<Key, List<Double>>> sorted(Map<Key, List<Double>> groups, Comparator<Key> order) {
    return groups.entrySet().stream().sorted(Map.Entry.comparingByKey(order)).toList();
}

static String summary(List<Aggregate> aggregated, List<Map<String, String>> results) {
    List<String> parts = new ArrayList<>();
    parts.add("# Benchmark summary");
    parts.add("## Handshake RTTs\n\nMedian of the successful curl samples, the failed ones having exceeded the curl "
            + "time limit. RTT units are milliseconds divided by the profile RTT (not defined for `lan`).\n");
    parts.add(table(List.of("profile", "protocol", "mode", "n", "failed", "connect ms", "appconnect ms",
                    "first byte ms", "appconnect RTT", "first byte RTT", "tls_earlydata"),
            aggregated.stream().map(r -> List.<Object>of(r.profile(), r.protocol(), r.mode(), r.samples(), r.failed(),
                    fmt(r.value("connect_median_ms")), fmt(r.value("appconnect_median_ms")),
                    fmt(r.value("starttransfer_median_ms")), fmt(r.values().get("appconnect_median_rtt"), 2),
                    fmt(r.values().get("starttransfer_median_rtt"), 2), r.tlsEarlydata())).toList()));

    Map<Key, List<Double>> duration = grouped(results, Set.of("page-load"), "duration_ms", true);
    Map<Key, List<Double>> request = grouped(results, Set.of("page-load"), "request_p95_ms", true);
    Map<Key, int[]> runs = failedRuns(results, Set.of("page-load", "throughput"));
    parts.add("\n## Page load (64 tiles)\n\nWall-clock time of one 64-tile page load over a fresh connection set, "
            + "median and p95 over the iterations without failed requests.\n");
    parts.add(table(List.of("profile", "protocol", "runs", "runs with failures", "duration median ms",
                    "duration p95 ms", "request p95 median ms"),
            measured(runs, "page-load").stream().map(k -> List.<Object>of(k.profile(), k.protocol(), runs.get(k)[0],
                    runs.get(k)[1], fmt(median(duration.getOrDefault(k, List.of()))),
                    fmt(p95(duration.getOrDefault(k, List.of()))), fmt(median(request.getOrDefault(k, List.of())))))
                    .toList()));

    Map<Key, List<Double>> rate = grouped(results, Set.of("throughput"), "req_s", true);
    parts.add("\n## Throughput (32 clients)\n\nMedian over the runs without failed requests.\n");
    parts.add(table(List.of("profile", "protocol", "runs", "runs with failures", "req/s median"),
            measured(runs, "throughput").stream().map(k -> List.<Object>of(k.profile(), k.protocol(), runs.get(k)[0],
                    runs.get(k)[1], fmt(median(rate.getOrDefault(k, List.of()))))).toList()));

    Set<String> headers = Set.of("headers-sequential", "headers-concurrent");
    Map<Key, List<Double>> size = grouped(results, headers, "header_bytes", false);
    Map<Key, List<Double>> saving = grouped(results, headers, "header_savings_pct", false);
    parts.add("\n## Header compression (`/meta`, 1 connection)\n\nResponse and request header bytes on the wire as "
            + "reported by h2load; savings are relative to the decompressed size.\n");
    parts.add(table(List.of("scenario", "profile", "protocol", "variant", "runs", "header bytes", "savings %"),
            sorted(size, Comparator.comparing(Key::scenario).thenComparing(ORDER)).stream().map(e -> List.<Object>of(
                    e.getKey().scenario(), e.getKey().profile(), e.getKey().protocol(), e.getKey().variant(),
                    e.getValue().size(), fmt(median(e.getValue()), 0),
                    fmt(median(saving.getOrDefault(e.getKey(), List.of())), 2))).toList()));
    return "%s\n".formatted(String.join("\n", parts));
}

static String chart(List<Aggregate> aggregated, String mode) {
    Map<List<String>, Aggregate> rows = aggregated.stream().filter(r -> r.mode().equals(mode) && r.samples() > 0)
            .collect(Collectors.toMap(r -> List.of(r.profile(), r.protocol()), r -> r));
    List<String> series = PROTOCOLS.stream().filter(q -> rows.keySet().stream().anyMatch(k -> k.get(1).equals(q)))
            .toList();
    List<String> profiles = PROFILES.stream()
            .filter(p -> series.stream().anyMatch(q -> rows.containsKey(List.of(p, q)))).toList();
    if (profiles.isEmpty()) {
        return null;
    }
    int bar = 44, gap = 8, groupGap = 34, left = 60, top = 50, plotH = 300;
    int groupW = series.size() * bar + (series.size() - 1) * gap;
    int width = left + profiles.size() * (groupW + groupGap) + 20;
    double max = rows.values().stream().mapToDouble(r -> r.value("starttransfer_median_ms")).max().orElse(0);
    double peak = max == 0 ? 1 : max;
    int step = peak > 100 ? 50 : 10;
    int topMs = (int) Math.ceil(peak / step) * step;
    double scale = (double) plotH / topMs;
    int height = top + plotH + 80;
    int base = top + plotH;
    List<String> out = new ArrayList<>();
    out.add(("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"%d\" height=\"%d\" viewBox=\"0 0 %d %d\" "
            + "font-family=\"sans-serif\" font-size=\"12\">").formatted(width, height, width, height));
    out.add("<style>text{fill:#767676}.axis{stroke:#9a9a9a}.grid{stroke:#9a9a9a;stroke-opacity:.3}"
            + "@media (prefers-color-scheme:dark){text{fill:#c8c8c8}}</style>");
    out.add(("<text x=\"%d\" y=\"22\" font-size=\"14\" font-weight=\"bold\">Time to first byte, %s connections "
            + "(median, ms)</text>").formatted(left, mode));
    for (int tick = 0; tick <= topMs; tick += step) {
        double y = base - tick * scale;
        out.add("<line class=\"grid\" x1=\"%d\" y1=\"%s\" x2=\"%d\" y2=\"%s\"/>"
                .formatted(left, fmt(y), width - 10, fmt(y)));
        out.add("<text x=\"%d\" y=\"%s\" text-anchor=\"end\">%d</text>".formatted(left - 6, fmt(y + 4), tick));
    }
    out.add("<line class=\"axis\" x1=\"%d\" y1=\"%d\" x2=\"%d\" y2=\"%d\"/>".formatted(left, top, left, base));
    for (int gi = 0; gi < profiles.size(); gi++) {
        String profile = profiles.get(gi);
        int x0 = left + 12 + gi * (groupW + groupGap);
        for (int pi = 0; pi < series.size(); pi++) {
            String protocol = series.get(pi);
            Aggregate row = rows.get(List.of(profile, protocol));
            if (row == null) {
                continue;
            }
            int x = x0 + pi * (bar + gap);
            double c = row.value("connect_median_ms");
            double a = row.value("appconnect_median_ms");
            double s = row.value("starttransfer_median_ms");
            double y = base;
            List<Map.Entry<String, Double>> segments = List.of(Map.entry("connect", c),
                    Map.entry("appconnect", Math.max(a - c, 0)), Map.entry("firstbyte", Math.max(s - a, 0)));
            for (var segment : segments) {
                double h = segment.getValue() * scale;
                y -= h;
                out.add(("<rect x=\"%d\" y=\"%s\" width=\"%d\" height=\"%s\" fill=\"%s\"><title>%s %s %s: %s ms</title>"
                        + "</rect>").formatted(x, fmt(y), bar, fmt(h), COLORS.get(segment.getKey()), profile, protocol,
                        segment.getKey(), fmt(segment.getValue())));
            }
            double center = x + bar / 2.0;
            out.add("<text x=\"%s\" y=\"%s\" text-anchor=\"middle\">%s</text>".formatted(center, fmt(y - 4), fmt(s, 0)));
            out.add("<text x=\"%s\" y=\"%d\" text-anchor=\"middle\">%s</text>".formatted(center, base + 16, protocol));
        }
        out.add("<text x=\"%s\" y=\"%d\" text-anchor=\"middle\" font-weight=\"bold\">%s (%d ms RTT)</text>"
                .formatted(x0 + groupW / 2.0, base + 36, profile, PROFILE_RTT_MS.get(profile)));
    }
    int lx = left;
    List<Map.Entry<String, String>> legend = List.of(Map.entry("connect", "connect"),
            Map.entry("appconnect", "TLS/QUIC handshake"), Map.entry("firstbyte", "request to first byte"));
    for (var entry : legend) {
        out.add("<rect x=\"%d\" y=\"%d\" width=\"12\" height=\"12\" fill=\"%s\"/>"
                .formatted(lx, base + 52, COLORS.get(entry.getKey())));
        out.add("<text x=\"%d\" y=\"%d\">%s</text>".formatted(lx + 17, base + 62, entry.getValue()));
        lx += 40 + entry.getValue().length() * 7;
    }
    out.add("</svg>");
    return "%s\n".formatted(String.join("\n", out));
}
