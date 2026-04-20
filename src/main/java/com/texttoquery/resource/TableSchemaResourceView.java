package com.texttoquery.resource;

import java.util.List;

public record TableSchemaResourceView(
    String tableName,
    String description,
    String tableType,
    List<String> partitionColumns,
    List<String> timestampColumns,
    List<ResourceColumnView> columns,
    List<String> notes
) {
}
