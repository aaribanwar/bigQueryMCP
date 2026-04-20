package com.texttoquery.resource;

import java.time.Instant;
import java.util.List;

public record SchemaSnapshotResourceView(
    String metadataSource,
    String environment,
    boolean ready,
    Instant builtAt,
    int datasetCount,
    int tableCount,
    List<TableSchemaResourceView> tables
) {
}
