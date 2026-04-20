package com.texttoquery.mcp;

import com.texttoquery.resource.ResourceContentFactory;
import com.texttoquery.resource.SchemaSnapshotResourceView;
import com.texttoquery.resource.TableSchemaResourceView;
import com.texttoquery.schema.DatasetMetadata;
import com.texttoquery.schema.SchemaInitializationManager;
import com.texttoquery.schema.SchemaSnapshot;
import com.texttoquery.schema.TableMetadata;
import java.util.List;
import tools.jackson.databind.ObjectMapper;
import org.springframework.ai.mcp.annotation.McpArg;
import org.springframework.ai.mcp.annotation.McpResource;
import org.springframework.stereotype.Component;

@Component
public class SchemaResources {

  private final SchemaInitializationManager schemaInitializationManager;
  private final ResourceContentFactory resourceContentFactory;
  private final ObjectMapper objectMapper;

  public SchemaResources(
      SchemaInitializationManager schemaInitializationManager,
      ResourceContentFactory resourceContentFactory,
      ObjectMapper objectMapper
  ) {
    this.schemaInitializationManager = schemaInitializationManager;
    this.resourceContentFactory = resourceContentFactory;
    this.objectMapper = objectMapper;
  }

  @McpResource(
      name = "schema_snapshot",
      title = "Schema Snapshot",
      uri = "schema://snapshot",
      description = "Current approved schema snapshot used by the MCP server",
      mimeType = "application/json"
  )
  public String schemaSnapshot() {
    SchemaSnapshot snapshot = requireReadySnapshot();
    return toJson(resourceContentFactory.schemaSnapshot(snapshot));
  }

  @McpResource(
      name = "table_schema",
      title = "Table Schema",
      uri = "schema://tables/{tableName}",
      description = "Schema details for one approved table",
      mimeType = "application/json"
  )
  public String tableSchema(
      @McpArg(name = "tableName", description = "Fully qualified table name from the approved schema", required = true)
      String tableName
  ) {
    SchemaSnapshot snapshot = requireReadySnapshot();
    TableMetadata table = snapshot.datasets().stream()
        .map(DatasetMetadata::tables)
        .flatMap(List::stream)
        .filter(candidate -> candidate.tableName().equals(tableName))
        .findFirst()
        .orElseThrow(() -> new IllegalArgumentException("Approved table not found: " + tableName));
    return toJson(resourceContentFactory.tableSchema(table));
  }

  private SchemaSnapshot requireReadySnapshot() {
    if (!schemaInitializationManager.isReady() || schemaInitializationManager.currentSnapshot().isEmpty()) {
      throw new IllegalStateException("Schema metadata is not ready yet; call get_schema_status for lifecycle details");
    }
    return schemaInitializationManager.currentSnapshot().orElseThrow();
  }

  private String toJson(Object value) {
    try {
      return objectMapper.writeValueAsString(value);
    }
    catch (Exception exception) {
      throw new IllegalStateException("Failed to serialize schema resource", exception);
    }
  }
}
