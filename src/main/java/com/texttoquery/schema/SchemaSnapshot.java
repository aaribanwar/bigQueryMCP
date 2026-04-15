package com.texttoquery.schema;

import java.time.Instant;
import java.util.List;

public record SchemaSnapshot(
    String metadataSource,
    String environment,
    List<String> allowedTables,
    List<DatasetMetadata> datasets,
    Instant builtAt,
    boolean ready
) {

  public int datasetCount() {
    return datasets.size();
  }

  public int tableCount() {
    return datasets.stream().mapToInt(dataset -> dataset.tables().size()).sum();
  }

  public List<String> exampleQualifiedTableNames() {
    return allowedTables.stream().limit(3).toList();
  }
}
