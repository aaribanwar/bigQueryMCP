package com.texttoquery.model.query;

import java.util.List;

public record QueryContextResponse(
    String defaultProjectId,
    List<String> allowedDatasets,
    boolean fullyQualifiedNamesRequired,
    List<String> exampleQualifiedTableNames,
    List<RelevantTable> relevantTables,
    List<RelevantColumn> relevantColumns,
    List<String> partitionColumns,
    List<String> timestampColumns,
    List<String> ambiguityWarnings,
    List<String> notes
) {
}
