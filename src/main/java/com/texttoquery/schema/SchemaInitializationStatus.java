package com.texttoquery.schema;

import java.time.Instant;

public record SchemaInitializationStatus(
    SchemaState state,
    String message,
    Instant startedAt,
    Instant completedAt,
    String errorCode,
    int datasetCount,
    int tableCount
) {
}
