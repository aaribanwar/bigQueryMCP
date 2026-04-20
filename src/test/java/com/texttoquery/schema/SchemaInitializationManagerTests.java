package com.texttoquery.schema;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.texttoquery.config.MetadataApiProperties;
import com.texttoquery.metadata.MetadataGateway;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class SchemaInitializationManagerTests {

  @Test
  void initializeMarksManagerReadyWhenGatewaySucceeds() {
    MetadataApiProperties properties = new MetadataApiProperties("https://metadata.example", "test", List.of("analytics.requests"), true, true);
    MetadataGateway gateway = ignored -> new SchemaSnapshot(
        "https://metadata.example",
        "test",
        List.of("analytics.requests"),
        List.of(new DatasetMetadata("analytics", List.of())),
        Instant.parse("2026-04-14T00:00:00Z"),
        true
    );

    SchemaInitializationManager manager = new SchemaInitializationManager(gateway, properties);
    manager.initialize();

    assertTrue(manager.isReady());
    assertTrue(manager.currentSnapshot().isPresent());
    assertEquals(SchemaState.READY, manager.currentStatus().state());
    assertEquals(1, manager.currentStatus().datasetCount());
    assertEquals(0, manager.currentStatus().tableCount());
  }

  @Test
  void initializeStoresSnapshotContentsCorrectly() {
    MetadataApiProperties properties = new MetadataApiProperties("https://metadata.example", "prod", List.of("analytics.orders"), true, true);
    TableMetadata table = new TableMetadata("analytics", "analytics.orders", "EXTERNAL_TABLE", "Orders table", List.of(), List.of("order_date"), List.of("created_at"));
    MetadataGateway gateway = ignored -> new SchemaSnapshot(
        "https://metadata.example",
        "prod",
        List.of("analytics.orders"),
        List.of(new DatasetMetadata("analytics", List.of(table))),
        Instant.parse("2026-04-14T00:00:00Z"),
        true
    );

    SchemaInitializationManager manager = new SchemaInitializationManager(gateway, properties);
    manager.initialize();

    SchemaSnapshot snapshot = manager.currentSnapshot().orElseThrow();
    assertEquals("prod", snapshot.environment());
    assertEquals(List.of("analytics.orders"), snapshot.allowedTables());
    assertNotNull(snapshot.builtAt());
    assertEquals(1, snapshot.tableCount());
  }

  @Test
  void initializeMarksManagerFailedWhenBaseUrlIsBlank() {
    MetadataApiProperties properties = new MetadataApiProperties("", "test", List.of(), true, true);
    MetadataGateway gateway = ignored -> { throw new IllegalStateException("should not be called"); };

    SchemaInitializationManager manager = new SchemaInitializationManager(gateway, properties);
    manager.initialize();

    assertFalse(manager.isReady());
    assertTrue(manager.currentSnapshot().isEmpty());
    assertEquals(SchemaState.FAILED, manager.currentStatus().state());
    assertEquals("SCHEMA_INITIALIZATION_FAILED", manager.currentStatus().errorCode());
  }

  @Test
  void initializeMarksManagerFailedWhenIntegrationIsDisabled() {
    MetadataApiProperties properties = new MetadataApiProperties("https://metadata.example", "test", List.of(), false, true);
    MetadataGateway gateway = ignored -> { throw new IllegalStateException("should not be called"); };

    SchemaInitializationManager manager = new SchemaInitializationManager(gateway, properties);
    manager.initialize();

    assertFalse(manager.isReady());
    assertTrue(manager.currentSnapshot().isEmpty());
    assertEquals(SchemaState.FAILED, manager.currentStatus().state());
    assertEquals("SCHEMA_INITIALIZATION_FAILED", manager.currentStatus().errorCode());
  }

  @Test
  void initializeMarksManagerFailedWhenEnvironmentIsBlank() {
    MetadataApiProperties properties = new MetadataApiProperties("https://metadata.example", "", List.of(), true, true);
    MetadataGateway gateway = ignored -> { throw new IllegalStateException("should not be called"); };

    SchemaInitializationManager manager = new SchemaInitializationManager(gateway, properties);
    manager.initialize();

    assertFalse(manager.isReady());
    assertTrue(manager.currentSnapshot().isEmpty());
    assertEquals(SchemaState.FAILED, manager.currentStatus().state());
    assertEquals("SCHEMA_INITIALIZATION_FAILED", manager.currentStatus().errorCode());
  }

  @Test
  void initializeMarksManagerFailedWhenGatewayThrows() {
    MetadataApiProperties properties = new MetadataApiProperties("https://metadata.example", "test", List.of(), true, true);
    MetadataGateway gateway = ignored -> { throw new RuntimeException("upstream metadata API unavailable"); };

    SchemaInitializationManager manager = new SchemaInitializationManager(gateway, properties);
    manager.initialize();

    assertFalse(manager.isReady());
    assertTrue(manager.currentSnapshot().isEmpty());
    assertEquals(SchemaState.FAILED, manager.currentStatus().state());
    assertEquals("SCHEMA_INITIALIZATION_FAILED", manager.currentStatus().errorCode());
  }
}
