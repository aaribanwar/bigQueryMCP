package com.texttoquery.mcp;

import com.texttoquery.config.MetadataApiProperties;
import com.texttoquery.model.query.QueryContextRequest;
import com.texttoquery.model.query.QueryContextResponse;
import com.texttoquery.model.query.RelevantColumn;
import com.texttoquery.model.query.RelevantTable;
import com.texttoquery.schema.DatasetMetadata;
import com.texttoquery.schema.SchemaInitializationManager;
import com.texttoquery.schema.SchemaSnapshot;
import com.texttoquery.schema.TableMetadata;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

@Component
public class GetQueryContextTool {

  private final MetadataApiProperties metadataApiProperties;
  private final SchemaInitializationManager schemaInitializationManager;

  public GetQueryContextTool(
      MetadataApiProperties metadataApiProperties,
      SchemaInitializationManager schemaInitializationManager
  ) {
    this.metadataApiProperties = metadataApiProperties;
    this.schemaInitializationManager = schemaInitializationManager;
  }

  @McpTool(name = "get_query_context", description = "Return deterministic Hive-style schema guidance for a question")
  public QueryContextResponse getQueryContext(
      @Valid @McpToolParam(description = "Question plus optional dataset hints and maxTables") QueryContextRequest request
  ) {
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
    List<String> tables = request.preferredDatasets() == null || request.preferredDatasets().isEmpty()
        ? snapshot.allowedTables()
        : request.preferredDatasets();
    List<TableMetadata> matchingTables = snapshot.datasets().stream()
        .map(DatasetMetadata::tables)
        .flatMap(List::stream)
        .filter(table -> tables.contains(table.tableName()))
        .limit(request.maxTables() == null ? 5 : request.maxTables())
        .toList();

    return new QueryContextResponse(
        snapshot.environment(),
        tables,
        metadataApiProperties.fullyQualifiedNamesRequired(),
        snapshot.exampleQualifiedTableNames(),
        matchingTables.stream()
            .map(table -> new RelevantTable(table.tableName(), table.description()))
            .toList(),
        matchingTables.stream()
            .flatMap(table -> table.columns().stream().limit(6)
                .map(column -> new RelevantColumn(table.tableName(), column.name(), column.dataType(), column.description())))
            .toList(),
        matchingTables.stream().flatMap(table -> table.partitionColumns().stream()).distinct().toList(),
        matchingTables.stream().flatMap(table -> table.timestampColumns().stream()).distinct().toList(),
        List.of("Context currently comes from local fixture metadata until metadata API integration is implemented"),
        List.of(
            "Use Hive-style qualified table names when appropriate",
            "Prefer filtering on partition/date columns when available",
            "The current fixture includes only the approved table metadata that has been provided so far"
        )
    );
  }
}
