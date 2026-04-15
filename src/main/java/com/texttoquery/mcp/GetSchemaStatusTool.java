package com.texttoquery.mcp;

import com.texttoquery.model.status.SchemaStatusResponse;
import com.texttoquery.schema.SchemaInitializationStatus;
import com.texttoquery.schema.SchemaInitializationManager;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.stereotype.Component;

@Component
public class GetSchemaStatusTool {

  private final SchemaInitializationManager schemaInitializationManager;

  public GetSchemaStatusTool(SchemaInitializationManager schemaInitializationManager) {
    this.schemaInitializationManager = schemaInitializationManager;
  }

  @McpTool(name = "get_schema_status", description = "Return schema initialization readiness status")
  public SchemaStatusResponse getSchemaStatus() {
    SchemaInitializationStatus status = schemaInitializationManager.currentStatus();
    return new SchemaStatusResponse(
        status.state().name(),
        status.message(),
        schemaInitializationManager.isReady(),
        status.startedAt(),
        status.completedAt(),
        status.errorCode(),
        status.datasetCount(),
        status.tableCount()
    );
  }
}
