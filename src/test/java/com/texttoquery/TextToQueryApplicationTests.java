package com.texttoquery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.texttoquery.schema.SchemaInitializationManager;
import com.texttoquery.schema.SchemaState;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class TextToQueryApplicationTests {

  @Autowired
  SchemaInitializationManager schemaInitializationManager;

  @Test
  void contextLoads() {
    // application.yaml provides valid stub config and StubMetadataGateway reads from the
    // local fixture file — so the schema initializes successfully at startup.
    // This test will need revisiting when the real metadata API client replaces the stub.
    assertEquals(SchemaState.READY, schemaInitializationManager.currentStatus().state());
    assertTrue(schemaInitializationManager.isReady());
    assertTrue(schemaInitializationManager.currentSnapshot().isPresent());
  }

}
