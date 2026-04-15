package com.texttoquery.model.status;

import java.time.Instant;

public record SchemaStatusResponse(
    String state,
    String message,
    boolean ready,
    Instant startedAt,
    Instant completedAt,
    String errorCode,
    int datasetCount,
    int tableCount
) {
}
