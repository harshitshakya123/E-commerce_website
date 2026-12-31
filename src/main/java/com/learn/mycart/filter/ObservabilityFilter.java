package com.learn.mycart.filter;

import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * ObservabilityFilter: Lightweight request/response observability for MyCart.
 * Tracks per-path request counts, total latency (ms), error counts.
 * Injects X-Trace-ID header for basic distributed-trace correlation.
 * Emits structured JSON logs on each request to stdout (Tomcat access log).
 * Exposes accumulated metrics in Prometheus text format via /metrics.
 */
public class ObservabilityFilter implements Filter {

    // Thread-safe per-path metric counters
    private static final ConcurrentHashMap<String, AtomicLong> requestCounts  = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, AtomicLong> totalLatencyMs = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, AtomicLong> errorCounts    = new ConcurrentHashMap<>();
    private static final AtomicLong globalRequests = new AtomicLong(0);
    private static final long startTimeMs = System.currentTimeMillis();

    @Override
    public void init(FilterConfig filterConfig) {
        System.out.println("{\"event\":\"observability_init\",\"message\":\"ObservabilityFilter started\"}");
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest  httpReq = (HttpServletRequest)  req;
        HttpServletResponse httpRes = (HttpServletResponse) res;

        // Assign a lightweight trace ID per request
        String traceId = UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        httpRes.setHeader("X-Trace-ID", traceId);

        String path = normalizePath(httpReq.getRequestURI());
        long startMs = System.currentTimeMillis();

        try {
            chain.doFilter(req, res);
        } finally {
            long durationMs = System.currentTimeMillis() - startMs;
            int status = httpRes.getStatus();
            globalRequests.incrementAndGet();
            requestCounts .computeIfAbsent(path, k -> new AtomicLong()).incrementAndGet();
            totalLatencyMs.computeIfAbsent(path, k -> new AtomicLong()).addAndGet(durationMs);
            if (status >= 500) {
                errorCounts.computeIfAbsent(path, k -> new AtomicLong()).incrementAndGet();
            }

            // Structured JSON log line to stdout
            System.out.printf("{\"trace_id\":\"%s\",\"method\":\"%s\",\"path\":\"%s\",\"status\":%d,\"duration_ms\":%d}%n",
                    traceId, httpReq.getMethod(), path, status, durationMs);
        }
    }

    @Override
    public void destroy() {}

    /** Returns Prometheus exposition format for all collected metrics. */
    public static String getPrometheusMetrics() {
        StringBuilder sb = new StringBuilder();
        sb.append("# HELP mycart_uptime_seconds Application uptime in seconds\n");
        sb.append("# TYPE mycart_uptime_seconds gauge\n");
        sb.append(String.format("mycart_uptime_seconds %.2f%n",
                (System.currentTimeMillis() - startTimeMs) / 1000.0));

        sb.append("# HELP mycart_requests_total Total HTTP requests per path\n");
        sb.append("# TYPE mycart_requests_total counter\n");
        for (java.util.Map.Entry<String, AtomicLong> entry : requestCounts.entrySet()) {
            sb.append(String.format("mycart_requests_total{path=\"%s\"} %d%n",
                    entry.getKey(), entry.getValue().get()));
        }

        sb.append("# HELP mycart_request_duration_ms_total Total request latency per path in ms\n");
        sb.append("# TYPE mycart_request_duration_ms_total counter\n");
        for (java.util.Map.Entry<String, AtomicLong> entry : totalLatencyMs.entrySet()) {
            sb.append(String.format("mycart_request_duration_ms_total{path=\"%s\"} %d%n",
                    entry.getKey(), entry.getValue().get()));
        }

        sb.append("# HELP mycart_request_avg_duration_ms Average request latency per path in ms\n");
        sb.append("# TYPE mycart_request_avg_duration_ms gauge\n");
        for (java.util.Map.Entry<String, AtomicLong> entry : totalLatencyMs.entrySet()) {
            long count = requestCounts.getOrDefault(entry.getKey(), new AtomicLong(1)).get();
            long avg = count > 0 ? entry.getValue().get() / count : 0;
            sb.append(String.format("mycart_request_avg_duration_ms{path=\"%s\"} %d%n",
                    entry.getKey(), avg));
        }

        sb.append("# HELP mycart_errors_total Total 5xx errors per path\n");
        sb.append("# TYPE mycart_errors_total counter\n");
        for (java.util.Map.Entry<String, AtomicLong> entry : errorCounts.entrySet()) {
            sb.append(String.format("mycart_errors_total{path=\"%s\"} %d%n",
                    entry.getKey(), entry.getValue().get()));
        }

        sb.append("# HELP mycart_requests_global_total Global request count\n");
        sb.append("# TYPE mycart_requests_global_total counter\n");
        sb.append(String.format("mycart_requests_global_total %d%n", globalRequests.get()));
        return sb.toString();
    }

    private String normalizePath(String uri) {
        if (uri == null) return "/";
        // Strip context path, collapse dynamic segments
        if (uri.startsWith("/api")) return "/api";
        if (uri.endsWith(".jsp")) {
            int slash = uri.lastIndexOf('/');
            return slash >= 0 ? uri.substring(slash) : uri;
        }
        if (uri.endsWith("Servlet")) return uri;
        return uri.length() > 30 ? uri.substring(0, 30) : uri;
    }
}
