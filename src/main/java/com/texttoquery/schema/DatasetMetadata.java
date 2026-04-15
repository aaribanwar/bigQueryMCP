package com.texttoquery.schema;

import java.util.List;

public record DatasetMetadata(
    String datasetName,
    List<TableMetadata> tables
) {
}
