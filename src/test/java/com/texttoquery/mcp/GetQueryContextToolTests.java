package com.texttoquery.mcp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.texttoquery.config.MetadataApiProperties;
import com.texttoquery.model.query.QueryContextRequest;
import com.texttoquery.model.query.QueryContextResponse;
import com.texttoquery.query.QueryContextService;
import com.texttoquery.schema.ColumnMetadata;
import com.texttoquery.schema.DatasetMetadata;
import com.texttoquery.schema.SchemaInitializationManager;
import com.texttoquery.schema.SchemaSnapshot;
import com.texttoquery.schema.TableMetadata;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class GetQueryContextToolTests {

  private static final MetadataApiProperties PROPERTIES =
      new MetadataApiProperties("https://metadata.example", "test", List.of(), true, true);

  private static TableMetadata table(String name, int columnCount) {
    List<ColumnMetadata> columns = new java.util.ArrayList<>();
    columns.add(new ColumnMetadata("event_date", "STRING", true, "Partition date"));
    columns.add(new ColumnMetadata("created_at", "TIMESTAMP", true, "Created timestamp"));
    columns.addAll(java.util.stream.IntStream.range(0, Math.max(0, columnCount - 2))
        .mapToObj(i -> new ColumnMetadata("col_" + i, "STRING", true, "Column " + i))
        .toList());
    return new TableMetadata("analytics", name, "EXTERNAL_TABLE", "Description of " + name, columns, List.of("event_date"), List.of("created_at"));
  }

  private static SchemaInitializationManager readyManager(List<TableMetadata> tables) {
    SchemaSnapshot snapshot = new SchemaSnapshot(
        "https://metadata.example",
        "test",
        tables.stream().map(TableMetadata::tableName).toList(),
        List.of(new DatasetMetadata("analytics", tables)),
        Instant.now(),
        true
    );
    return new SchemaInitializationManager(
        ignored -> snapshot,
        PROPERTIES
    ) {
      @Override
      public boolean isReady() {
        return true;
      }

      @Override
      public Optional<SchemaSnapshot> currentSnapshot() {
        return Optional.of(snapshot);
      }
    };
  }

  private static SchemaInitializationManager notReadyManager() {
    return new SchemaInitializationManager(
        ignored -> {
          throw new IllegalStateException("should not be called");
        },
        PROPERTIES
    ) {
      @Override
      public boolean isReady() {
        return false;
      }
    };
  }

  private static GetQueryContextTool toolWithManager(SchemaInitializationManager manager) {
    QueryContextService service = new QueryContextService(PROPERTIES, manager);
    return new GetQueryContextTool(service);
  }

  @Test
  void returnsSchemaNotReadyWhenManagerIsNotReady() {
    GetQueryContextTool tool = toolWithManager(notReadyManager());
    QueryContextRequest request = new QueryContextRequest("show me orders", null, null);

    QueryContextResponse response = tool.getQueryContext(request);

    assertTrue(response.ambiguityWarnings().contains("SCHEMA_NOT_READY"));
    assertTrue(response.relevantTables().isEmpty());
    assertTrue(response.relevantColumns().isEmpty());
  }

  @Test
  void returnsAllTablesFromSnapshotWhenNoPreferredTablesGiven() {
    List<TableMetadata> tables = List.of(table("analytics.orders", 2), table("analytics.sessions", 2));
    GetQueryContextTool tool = toolWithManager(readyManager(tables));
    QueryContextRequest request = new QueryContextRequest("show me data", null, null);

    QueryContextResponse response = tool.getQueryContext(request);

    assertEquals(List.of("analytics.orders", "analytics.sessions"), response.relevantTables().stream().map(t -> t.tableName()).toList());
    assertEquals(List.of("analytics.orders", "analytics.sessions"), response.allowedDatasets());
  }

  @Test
  void filtersTablesByPreferredTables() {
    List<TableMetadata> tables = List.of(table("analytics.orders", 2), table("analytics.sessions", 2));
    GetQueryContextTool tool = toolWithManager(readyManager(tables));
    QueryContextRequest request = new QueryContextRequest("show me orders", List.of("analytics.orders"), null);

    QueryContextResponse response = tool.getQueryContext(request);

    assertEquals(1, response.relevantTables().size());
    assertEquals("analytics.orders", response.relevantTables().get(0).tableName());
    assertEquals(List.of("analytics.orders"), response.allowedDatasets());
  }

  @Test
  void respectsMaxTablesLimit() {
    List<TableMetadata> tables = List.of(
        table("analytics.a", 1),
        table("analytics.b", 1),
        table("analytics.c", 1)
    );
    GetQueryContextTool tool = toolWithManager(readyManager(tables));
    QueryContextRequest request = new QueryContextRequest("give me something", null, 1);

    QueryContextResponse response = tool.getQueryContext(request);

    assertEquals(1, response.relevantTables().size());
    assertEquals(List.of("analytics.a"), response.allowedDatasets());
  }

  @Test
  void columnsAreCappedAtSixPerTableAndIncludePriorityMetadata() {
    List<TableMetadata> tables = List.of(table("analytics.wide", 10));
    GetQueryContextTool tool = toolWithManager(readyManager(tables));
    QueryContextRequest request = new QueryContextRequest("query the wide table", null, null);

    QueryContextResponse response = tool.getQueryContext(request);

    assertEquals(6, response.relevantColumns().size());
    assertTrue(response.relevantColumns().stream().anyMatch(c -> c.columnName().equals("event_date")));
    assertTrue(response.relevantColumns().stream().anyMatch(c -> c.columnName().equals("created_at")));
    assertTrue(response.partitionColumns().contains("event_date"));
    assertTrue(response.timestampColumns().contains("created_at"));
    assertTrue(response.notes().stream().anyMatch(note -> note.contains("partitioned by event_date")));
  }
}
