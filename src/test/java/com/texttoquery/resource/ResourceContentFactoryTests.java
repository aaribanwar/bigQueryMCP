package com.texttoquery.resource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.texttoquery.schema.ColumnMetadata;
import com.texttoquery.schema.DatasetMetadata;
import com.texttoquery.schema.SchemaSnapshot;
import com.texttoquery.schema.TableMetadata;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class ResourceContentFactoryTests {

  private final ResourceContentFactory factory = new ResourceContentFactory();

  @Test
  void schemaSnapshotIncludesTablesAndColumns() {
    TableMetadata table = new TableMetadata(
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
    SchemaSnapshot snapshot = new SchemaSnapshot(
        "https://metadata.example",
        "dev",
        List.of("analytics.orders"),
        List.of(new DatasetMetadata("analytics", List.of(table))),
        Instant.parse("2026-04-20T06:30:01Z"),
        true
    );

    SchemaSnapshotResourceView view = factory.schemaSnapshot(snapshot);

    assertEquals("https://metadata.example", view.metadataSource());
    assertEquals(1, view.tableCount());
    assertEquals(1, view.tables().size());
    assertEquals("analytics.orders", view.tables().get(0).tableName());
    assertEquals(2, view.tables().get(0).columns().size());
    assertTrue(view.tables().get(0).notes().stream().anyMatch(note -> note.contains("partition columns dt")));
  }

  @Test
  void guidanceResourcesIncludeRulesAndUnverifiedItems() {
    GuidanceResourceView hive = factory.hiveQueryConventions();
    GuidanceResourceView bigred3 = factory.bigRed3PlatformCaveats();
    GuidanceResourceView policy = factory.validationPolicy();

    assertFalse(hive.rules().isEmpty());
    assertTrue(hive.rules().stream().anyMatch(rule -> rule.id().equals("explicit-columns")));
    assertFalse(bigred3.unverifiedItems().isEmpty());
    assertTrue(policy.rules().stream().anyMatch(rule -> rule.id().equals("error-unknown-table")));
  }
}
