# Milestone 2 Plan

## Status
- Milestone 1 completed
- MCP transport: Streamable HTTP
- MCP endpoint: `/mcp`
- Registered tools: 4
- Tool implementations: stubbed
- Current schema readiness: stub READY state

## Objective
Build the schema lifecycle foundation for the BigQuery-only MCP server without yet implementing full BigQuery metadata discovery.

## Goals
- Introduce a real `SchemaSnapshot`
- Replace stub-only lifecycle handling with explicit initialization state transitions
- Add a thin `BigQueryGateway` abstraction for later BigQuery integration
- Surface deterministic readiness and failure information through `get_schema_status`
- Keep `get_query_context`, `validate_sql`, and `execute_sql` behavior stable while wiring them to lifecycle state

## In Scope
- `SchemaSnapshot`
- `DatasetMetadata`
- `TableMetadata`
- `ColumnMetadata`
- `SchemaInitializationManager` lifecycle update
- `SchemaInitializationStatus` enrichment
- `BigQueryGateway` interface and stub implementation
- startup state transition logging
- deterministic not-ready / failed responses

## Out of Scope
- BigQuery `INFORMATION_SCHEMA` exploration
- dry-run validation
- real query execution
- audit service
- advanced query context ranking

## Planned Files To Create
- `src/main/java/com/texttoquery/schema/SchemaSnapshot.java`
- `src/main/java/com/texttoquery/schema/DatasetMetadata.java`
- `src/main/java/com/texttoquery/schema/TableMetadata.java`
- `src/main/java/com/texttoquery/schema/ColumnMetadata.java`
- `src/main/java/com/texttoquery/schema/SchemaInitializationException.java`
- `src/main/java/com/texttoquery/bigquery/BigQueryGateway.java`
- `src/main/java/com/texttoquery/bigquery/StubBigQueryGateway.java`

## Planned Files To Modify
- `src/main/java/com/texttoquery/schema/SchemaInitializationManager.java`
- `src/main/java/com/texttoquery/schema/SchemaInitializationStatus.java`
- `src/main/java/com/texttoquery/schema/SchemaState.java`
- `src/main/java/com/texttoquery/mcp/GetSchemaStatusTool.java`
- `src/main/java/com/texttoquery/mcp/GetQueryContextTool.java`
- `src/main/resources/application.yaml`

## Expected Behavior
- startup enters `INITIALIZING`
- successful initialization creates a `SchemaSnapshot` and moves to `READY`
- initialization failure moves to `FAILED`
- `get_schema_status` returns machine-readable lifecycle info
- tools can detect and report not-ready state consistently

## Acceptance Criteria
- lifecycle transitions are visible and testable
- snapshot object exists and is stored centrally
- status response contains timestamps and counts
- app still starts and MCP tools remain registered
- manual inspector test still works on `/mcp`

## Validation
- `./mvnw test`
- Spring Boot startup
- MCP Inspector using Streamable HTTP at `http://localhost:8080/mcp`
