package com.texttoquery.support;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class McpHttpLoggingFilter extends OncePerRequestFilter {

  private static final Logger log = LoggerFactory.getLogger(McpHttpLoggingFilter.class);

  @Override
  protected boolean shouldNotFilter(HttpServletRequest request) {
    String uri = request.getRequestURI();
    if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
      return true;
    }
    return !(uri.startsWith("/mcp") && (
        "GET".equalsIgnoreCase(request.getMethod())
            || "POST".equalsIgnoreCase(request.getMethod())
            || "DELETE".equalsIgnoreCase(request.getMethod())
    ));
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request,
      HttpServletResponse response,
      FilterChain filterChain
  ) throws ServletException, IOException {
    long startNanos = System.nanoTime();
    String query = request.getQueryString();
    String target = query == null ? request.getRequestURI() : request.getRequestURI() + "?" + query;

    log.info("MCP HTTP request started: method={} target={}", request.getMethod(), target);
    try {
      filterChain.doFilter(request, response);
    }
    finally {
      long durationMs = (System.nanoTime() - startNanos) / 1_000_000;
      log.info(
          "MCP HTTP request completed: method={} target={} status={} durationMs={}",
          request.getMethod(),
          target,
          response.getStatus(),
          durationMs
      );
    }
  }
}
