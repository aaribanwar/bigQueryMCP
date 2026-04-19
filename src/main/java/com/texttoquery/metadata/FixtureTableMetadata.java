package com.texttoquery.metadata;

import java.util.List;

public record FixtureTableMetadata(
    String name,
    String description,
    List<String> partitionColumns,
    List<String> timestampColumns,
    List<FixtureColumnMetadata> columns
) {
}
