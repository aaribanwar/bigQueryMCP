package com.texttoquery.schema;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
  void initializeMarksManagerFailedWhenConfigurationIsInvalid() {
    MetadataApiProperties properties = new MetadataApiProperties("", "test", List.of(), true, true);
    MetadataGateway gateway = ignored -> new SchemaSnapshot(
        "https://metadata.example",
        "test",
        List.of(),
        List.of(),
        Instant.now(),
        true
    );

    SchemaInitializationManager manager = new SchemaInitializationManager(gateway, properties);
    manager.initialize();

    assertFalse(manager.isReady());
    assertTrue(manager.currentSnapshot().isEmpty());
    assertEquals(SchemaState.FAILED, manager.currentStatus().state());
    assertEquals("SCHEMA_INITIALIZATION_FAILED", manager.currentStatus().errorCode());
  }
}
