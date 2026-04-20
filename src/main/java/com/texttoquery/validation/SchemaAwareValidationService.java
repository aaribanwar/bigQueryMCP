package com.texttoquery.validation;

import com.texttoquery.model.validation.ValidationIssue;
import com.texttoquery.schema.DatasetMetadata;
import com.texttoquery.schema.SchemaInitializationManager;
import com.texttoquery.schema.SchemaSnapshot;
import com.texttoquery.schema.TableMetadata;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class SchemaAwareValidationService {

  private final SchemaInitializationManager schemaInitializationManager;
  private final SqlReferenceExtractor sqlReferenceExtractor;

  public SchemaAwareValidationService(
      SchemaInitializationManager schemaInitializationManager,
      SqlReferenceExtractor sqlReferenceExtractor
  ) {
    this.schemaInitializationManager = schemaInitializationManager;
    this.sqlReferenceExtractor = sqlReferenceExtractor;
  }

  public List<ValidationIssue> validateAgainstSchema(String sql) {
    if (!schemaInitializationManager.isReady() || schemaInitializationManager.currentSnapshot().isEmpty()) {
      return List.of(new ValidationIssue(
          "SCHEMA_NOT_READY",
          "Schema metadata is not ready yet; metadata-backed validation could not be completed",
          "WARN"
      ));
    }

    SchemaSnapshot snapshot = schemaInitializationManager.currentSnapshot().orElseThrow();
    Map<String, TableMetadata> tableByName = snapshot.datasets().stream()
        .map(DatasetMetadata::tables)
        .flatMap(List::stream)
        .collect(Collectors.toMap(table -> table.tableName().toLowerCase(Locale.ROOT), Function.identity()));

    List<ValidationIssue> issues = new ArrayList<>();
    List<String> referencedTables = sqlReferenceExtractor.extractReferencedTables(sql);

    for (String referencedTable : referencedTables) {
      TableMetadata table = tableByName.get(referencedTable.toLowerCase(Locale.ROOT));
      if (table == null) {
        issues.add(new ValidationIssue(
            "UNKNOWN_TABLE",
            "Referenced table is not in the approved schema snapshot: " + referencedTable,
            "ERROR"
        ));
        continue;
      }

      for (String partitionColumn : table.partitionColumns()) {
        if (!sqlReferenceExtractor.containsPartitionFilter(sql, partitionColumn)) {
          issues.add(new ValidationIssue(
              "MISSING_PARTITION_FILTER",
              "Query references partitioned table " + table.tableName() + " but does not filter on partition column " + partitionColumn,
              "WARN"
          ));
        }
      }
    }

    if (sqlReferenceExtractor.containsSelectStar(sql) && !referencedTables.isEmpty()) {
      issues.add(new ValidationIssue(
          "SELECT_STAR",
          "SELECT * is discouraged; prefer explicit columns from the approved schema",
          "WARN"
      ));
    }

    return List.copyOf(issues);
  }
}
