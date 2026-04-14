package com.texttoquery.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "text-to-query.audit")
public record AuditProperties(
    boolean logSqlText,
    boolean includeJobMetadata
) {
}
