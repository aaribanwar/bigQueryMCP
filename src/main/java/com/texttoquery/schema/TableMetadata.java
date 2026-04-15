package com.texttoquery.schema;

import java.util.List;

public record TableMetadata(
    String dataset,
    String tableName,
    String tableType,
    String description,
    List<ColumnMetadata> columns,
    List<String> partitionColumns,
    List<String> timestampColumns
) {
}
