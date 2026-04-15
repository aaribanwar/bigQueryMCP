package com.texttoquery.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "text-to-query.metadata-api")
public record MetadataApiProperties(
    String baseUrl,
    String environment,
    List<String> tables,
    boolean enabled,
    boolean fullyQualifiedNamesRequired
) {
}
