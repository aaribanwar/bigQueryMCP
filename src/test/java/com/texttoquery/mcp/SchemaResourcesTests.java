package com.texttoquery.mcp;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.texttoquery.config.MetadataApiProperties;
import com.texttoquery.resource.ResourceContentFactory;
import com.texttoquery.schema.ColumnMetadata;
import com.texttoquery.schema.DatasetMetadata;
import com.texttoquery.schema.SchemaInitializationManager;
import com.texttoquery.schema.SchemaSnapshot;
import com.texttoquery.schema.TableMetadata;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

class SchemaResourcesTests {

  private static final MetadataApiProperties PROPERTIES =
      new MetadataApiProperties("https://metadata.example", "dev", List.of(), true, true);

  private static TableMetadata table() {
    return new TableMetadata(
        "analytics",
        "analytics.orders",
        "EXTERNAL_TABLE",
        "Orders table",
        List.of(
            new ColumnMetadata("order_id", "string", true, "Order id"),
            new ColumnMetadata("dt", "date", true, "Partition date")
        ),
        List.of("dt"),
        List.of("created_at")
    );
  }

  private static SchemaInitializationManager readyManager() {
    TableMetadata table = table();
    SchemaSnapshot snapshot = new SchemaSnapshot(
        "https://metadata.example",
        "dev",
        List.of("analytics.orders"),
        List.of(new DatasetMetadata("analytics", List.of(table))),
        Instant.now(),
        true
    );
    return new SchemaInitializationManager(ignored -> snapshot, PROPERTIES) {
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
    return new SchemaInitializationManager(ignored -> {
      throw new IllegalStateException("should not be called");
    }, PROPERTIES) {
      @Override
      public boolean isReady() {
        return false;
      }
    };
  }

  @Test
  void schemaSnapshotReturnsCurrentSnapshot() {
    SchemaResources resources = new SchemaResources(readyManager(), new ResourceContentFactory(), new ObjectMapper());

    String view = resources.schemaSnapshot();

    assertTrue(view.contains("\"tableCount\":1"));
    assertTrue(view.contains("analytics.orders"));
  }

  @Test
  void tableSchemaReturnsRequestedApprovedTable() {
    SchemaResources resources = new SchemaResources(readyManager(), new ResourceContentFactory(), new ObjectMapper());

    String view = resources.tableSchema("analytics.orders");

    assertTrue(view.contains("analytics.orders"));
    assertTrue(view.contains("qualified table name"));
  }

  @Test
  void tableSchemaRejectsUnknownApprovedTable() {
    SchemaResources resources = new SchemaResources(readyManager(), new ResourceContentFactory(), new ObjectMapper());

    IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> resources.tableSchema("analytics.missing"));

    assertTrue(exception.getMessage().contains("Approved table not found"));
  }

  @Test
  void schemaResourcesRequireReadySnapshot() {
    SchemaResources resources = new SchemaResources(notReadyManager(), new ResourceContentFactory(), new ObjectMapper());

    IllegalStateException exception = assertThrows(IllegalStateException.class, resources::schemaSnapshot);

    assertTrue(exception.getMessage().contains("Schema metadata is not ready yet"));
  }
}
