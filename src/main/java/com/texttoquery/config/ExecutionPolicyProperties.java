package com.texttoquery.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "text-to-query.execution")
public record ExecutionPolicyProperties(
    int maxRows,
    int maxCellChars,
    boolean requireLimit
) {
}
