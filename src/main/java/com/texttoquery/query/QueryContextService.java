package com.texttoquery.query;

import com.texttoquery.config.MetadataApiProperties;
import com.texttoquery.model.query.QueryContextRequest;
import com.texttoquery.model.query.QueryContextResponse;
import com.texttoquery.model.query.RelevantColumn;
import com.texttoquery.model.query.RelevantTable;
import com.texttoquery.schema.ColumnMetadata;
import com.texttoquery.schema.DatasetMetadata;
import com.texttoquery.schema.SchemaInitializationManager;
import com.texttoquery.schema.SchemaSnapshot;
import com.texttoquery.schema.TableMetadata;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class QueryContextService {

  private static final int DEFAULT_MAX_TABLES = 5;
  private static final int MAX_COLUMNS_PER_TABLE = 6;

  private final MetadataApiProperties metadataApiProperties;
  private final SchemaInitializationManager schemaInitializationManager;

  public QueryContextService(
      MetadataApiProperties metadataApiProperties,
      SchemaInitializationManager schemaInitializationManager
  ) {
    this.metadataApiProperties = metadataApiProperties;
    this.schemaInitializationManager = schemaInitializationManager;
  }

  public QueryContextResponse getQueryContext(QueryContextRequest request) {
    if (!schemaInitializationManager.isReady()) {
      return new QueryContextResponse(
          metadataApiProperties.environment(),
          metadataApiProperties.tables() == null ? List.of() : List.copyOf(metadataApiProperties.tables()),
          metadataApiProperties.fullyQualifiedNamesRequired(),
          List.of(),
          List.of(),
          List.of(),
          List.of(),
          List.of(),
          List.of("SCHEMA_NOT_READY"),
          List.of("Schema metadata is not ready yet; call get_schema_status for lifecycle details")
      );
    }

    SchemaSnapshot snapshot = schemaInitializationManager.currentSnapshot()
        .orElseThrow(() -> new IllegalStateException("Schema snapshot is missing despite READY state"));
    List<String> targetTables = request.preferredTables() == null || request.preferredTables().isEmpty()
        ? snapshot.allowedTables()
        : request.preferredTables().stream()
            .filter(snapshot.allowedTables()::contains)
            .toList();

    List<TableMetadata> matchingTables = snapshot.datasets().stream()
        .map(DatasetMetadata::tables)
        .flatMap(List::stream)
        .filter(table -> targetTables.contains(table.tableName()))
        .limit(request.maxTables() == null ? DEFAULT_MAX_TABLES : request.maxTables())
        .toList();

    List<String> partitionColumns = matchingTables.stream()
        .flatMap(table -> table.partitionColumns().stream())
        .distinct()
        .toList();
    List<String> timestampColumns = matchingTables.stream()
        .flatMap(table -> table.timestampColumns().stream())
        .distinct()
        .toList();

    return new QueryContextResponse(
        snapshot.environment(),
        matchingTables.stream().map(TableMetadata::tableName).toList(),
        metadataApiProperties.fullyQualifiedNamesRequired(),
        matchingTables.stream().map(TableMetadata::tableName).limit(3).toList(),
        matchingTables.stream()
            .map(table -> new RelevantTable(table.tableName(), table.description()))
            .toList(),
        matchingTables.stream()
            .flatMap(table -> prioritizedColumns(table).stream())
            .map(column -> new RelevantColumn(column.tableName(), column.columnName(), column.dataType(), column.reason()))
            .toList(),
        partitionColumns,
        timestampColumns,
        buildWarnings(request, targetTables, matchingTables),
        buildNotes(matchingTables)
    );
  }

  private List<RelevantColumn> prioritizedColumns(TableMetadata table) {
    List<RelevantColumn> columns = new ArrayList<>();
    Set<String> added = new LinkedHashSet<>();

    for (String partitionColumn : table.partitionColumns()) {
      addIfPresent(columns, added, table, partitionColumn, "Partition column; prefer filtering on this column");
    }
    for (String timestampColumn : table.timestampColumns()) {
      addIfPresent(columns, added, table, timestampColumn, "Timestamp/date column useful for time filtering");
    }
    for (ColumnMetadata column : table.columns()) {
      if (columns.size() >= MAX_COLUMNS_PER_TABLE) {
        break;
      }
      if (added.add(column.name())) {
        columns.add(new RelevantColumn(
            table.tableName(),
            column.name(),
            column.dataType(),
            column.description() == null || column.description().isBlank() ? "Column from approved schema" : column.description()
        ));
      }
    }

    return columns;
  }

  private void addIfPresent(
      List<RelevantColumn> columns,
      Set<String> added,
      TableMetadata table,
      String columnName,
      String fallbackReason
  ) {
    if (columns.size() >= MAX_COLUMNS_PER_TABLE || !added.add(columnName)) {
      return;
    }
    table.columns().stream()
        .filter(column -> column.name().equals(columnName))
        .findFirst()
        .ifPresent(column -> columns.add(new RelevantColumn(
            table.tableName(),
            column.name(),
            column.dataType(),
            column.description() == null || column.description().isBlank() ? fallbackReason : column.description()
        )));
  }

  private List<String> buildWarnings(
      QueryContextRequest request,
      List<String> targetTables,
      List<TableMetadata> matchingTables
  ) {
    List<String> warnings = new ArrayList<>();
    if (request.preferredTables() != null && !request.preferredTables().isEmpty() && matchingTables.size() != targetTables.size()) {
      warnings.add("Some requested tables were not found in the approved schema snapshot");
    }
    if (matchingTables.isEmpty()) {
      warnings.add("No approved tables matched the current request");
    }
    return List.copyOf(warnings);
  }

  private List<String> buildNotes(List<TableMetadata> matchingTables) {
    List<String> notes = new ArrayList<>();
    notes.add("Context currently comes from local fixture metadata until metadata API integration is implemented");
    if (metadataApiProperties.fullyQualifiedNamesRequired()) {
      notes.add("Use fully qualified Hive-style table names when appropriate");
    }
    if (matchingTables.stream().anyMatch(table -> !table.partitionColumns().isEmpty())) {
      notes.add("Prefer filtering on partition/date columns when available");
    }
    matchingTables.stream()
        .filter(table -> !table.partitionColumns().isEmpty())
        .map(table -> String.format(
            Locale.ROOT,
            "Table %s is partitioned by %s",
            table.tableName(),
            String.join(", ", table.partitionColumns())
        ))
        .forEach(notes::add);
    matchingTables.stream()
        .filter(table -> !table.timestampColumns().isEmpty())
        .map(table -> String.format(
            Locale.ROOT,
            "Table %s has timestamp/date columns %s",
            table.tableName(),
            String.join(", ", table.timestampColumns())
        ))
        .forEach(notes::add);
    matchingTables.stream()
        .filter(table -> table.columns().size() > MAX_COLUMNS_PER_TABLE)
        .map(table -> String.format(Locale.ROOT, "Avoid SELECT * on wide table %s", table.tableName()))
        .forEach(notes::add);
    return List.copyOf(notes);
  }
}
