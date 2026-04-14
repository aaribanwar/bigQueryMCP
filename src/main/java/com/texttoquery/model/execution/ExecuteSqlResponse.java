package com.texttoquery.model.execution;

import java.util.List;
import java.util.Map;

public record ExecuteSqlResponse(
    String status,
    List<ExecutionColumn> columns,
    List<Map<String, Object>> rows,
    ExecutionMetadata execution,
    List<String> notes
) {
}
