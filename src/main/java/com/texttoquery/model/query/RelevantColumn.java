package com.texttoquery.model.query;

public record RelevantColumn(
    String tableName,
    String columnName,
    String dataType,
    String reason
) {
}
