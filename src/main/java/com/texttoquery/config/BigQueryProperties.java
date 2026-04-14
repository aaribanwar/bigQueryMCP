package com.texttoquery.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "text-to-query.bigquery")
public record BigQueryProperties(
    String projectId,
    String location,
    List<String> datasets,
    boolean dryRunEnabled,
    boolean fullyQualifiedNamesRequired
) {
}
