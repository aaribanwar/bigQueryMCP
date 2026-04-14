package com.texttoquery.model.execution;

public record ExecutionMetadata(
    String jobId,
    Long bytesProcessed,
    Long bytesBilled,
    Integer rowCount,
    boolean truncated,
    Long durationMs
) {
}
