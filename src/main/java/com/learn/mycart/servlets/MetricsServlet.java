package com.learn.mycart.servlets;

import java.io.IOException;
import java.io.PrintWriter;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.learn.mycart.filter.ObservabilityFilter;

/**
 * Lightweight Prometheus-compatible metrics endpoint.
 * Returns collected request counts, latency, and error totals in Prometheus text format.
 * Access at: GET /metrics
 */
public class MetricsServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.setContentType("text/plain; version=0.0.4; charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        PrintWriter out = response.getWriter();
        out.print(ObservabilityFilter.getPrometheusMetrics());
        out.flush();
    }
}
