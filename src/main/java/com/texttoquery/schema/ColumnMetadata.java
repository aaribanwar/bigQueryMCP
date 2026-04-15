package com.texttoquery.schema;

public record ColumnMetadata(
    String name,
    String dataType,
    boolean nullable,
    String description
) {
}
