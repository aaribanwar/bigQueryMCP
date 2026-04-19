# AGENTS.md

## ⛔ Mandatory Rules (Read First, Apply Always)

These rules apply at every context start, mid-session, and after any restart.
Violating any of them is a hard error, not a judgment call.

1. **NEVER make any code change without explicit user approval first.**
   - Describe the proposed change first: exact file path, what will change, and why.
   - Wait for the user to say "yes", "go ahead", "do it", or equivalent before editing.
   - If approval is ambiguous, do not act.

2. **NEVER commit, push, or create branches without explicit user instruction.**

3. **After a context restart, summarize the relevant repository context from this file and ask the user how to proceed.**
   - Do not resume implementation autonomously after restart.

4. **If any command, path, class name, endpoint, property key, or workflow is uncertain, say so explicitly.**
   - Do not invent repository structure, commands, or configuration.

5. **Do not claim a fix is verified, working, or confirmed unless it was actually validated** by:
   - a successful command,
   - a successful test,
   - a successful curl/API result,
   - or a user-confirmed outcome.

---

## Repository Context

### Known Facts
- **Language**: Java
- **Java version**: 21
- **Build tool**: Maven
- **Framework**: Spring Boot 4
- **Application style**: MCP server that helps an LLM write Hive-style analytical SQL, not a REST-only service
- **MCP transport**: Spring AI MCP server over **Streamable HTTP**
- **Current MCP endpoint**: `/mcp`
- **Configuration pattern**: grouped typed properties using `@ConfigurationProperties`
- **Configuration enablement**: explicit `@EnableConfigurationProperties`
- **DTO style**: Java records
- **Dependency injection style**: constructor injection with explicit constructors
- **Logging style**: SLF4J / Logback
- **Main class**: `com.texttoquery.TextToQueryApplication`
- **Primary metadata source direction**: external metadata API
- **Target query style**: Hive / HiveQL-like analytical SQL guidance and validation
- **Scope**: small set of known analytical tables, likely around 4 main tables
- **Do not introduce**: multi-datasource registries, backend switching, client-provided database URLs, server-side LLM calls in the core path, warehouse-specific execution logic in v1

### Current Project Intent
- **Tracking ticket**: `ATP-2810` - Text to SQL query generation
- This repo is an MCP server that uses **metadata from an API** to guide Hive-style SQL generation.
- The client-side LLM still generates candidate SQL.
- The server owns:
  - schema/context retrieval
  - deterministic query guidance/context
  - SQL validation
  - audit/logging
- The server does **not** execute SQL in v1.
- The user will copy/paste the final query into the real query engine.
- Preferred MCP tools for v1:
  - `get_schema_status`
  - `get_query_context`
  - `validate_sql`

### Current Implementation Status
- MCP server bootstraps successfully.
- Spring AI MCP tool scanning is working.
- **4 MCP tools are currently registered**.
- Current transport is configured as `STREAMABLE` in `src/main/resources/application.yaml`.
- Current tool implementations are still **stubbed or transitional**.
- `SchemaInitializationManager` now has a real lifecycle foundation and stores a placeholder snapshot.
- Current code still contains **BigQuery-oriented names** from the earlier direction and should be treated as transitional.
- Metadata API integration, Hive-style validation hardening, and focused query-context behavior are **not implemented yet**.
- `execute_sql` exists in code today but is no longer the preferred v1 direction.
- ATP-2810 has been updated with current progress and should be kept in sync as major milestones land.

### Confirmed Manual Test Workflow
Start the server:

```bash
./mvnw spring-boot:run
```

Run the MCP inspector:

```bash
npx @modelcontextprotocol/inspector
```

Use Inspector with:
- **Transport**: `Streamable HTTP`
- **URL**: `http://localhost:8080/mcp`

Known good validation already observed:
- Spring Boot starts on port `8080`
- MCP tool registration log shows `Registered tools: 4`
- Inspector works with Streamable HTTP on `/mcp`

---

## Confirmed Project Structure

```text
src/main/java/com/texttoquery/
├── bigquery/
│   ├── BigQueryGateway.java
│   └── StubBigQueryGateway.java
├── TextToQueryApplication.java
├── config/
│   ├── AuditProperties.java
│   ├── BigQueryProperties.java
│   └── ExecutionPolicyProperties.java
├── mcp/
│   ├── ExecuteSqlTool.java
│   ├── GetQueryContextTool.java
│   ├── GetSchemaStatusTool.java
│   └── ValidateSqlTool.java
├── model/
│   ├── execution/
│   │   ├── ExecuteSqlRequest.java
│   │   ├── ExecuteSqlResponse.java
│   │   ├── ExecutionColumn.java
│   │   └── ExecutionMetadata.java
│   ├── query/
│   │   ├── QueryContextRequest.java
│   │   ├── QueryContextResponse.java
│   │   ├── RelevantColumn.java
│   │   └── RelevantTable.java
│   ├── status/
│   │   └── SchemaStatusResponse.java
│   └── validation/
│       ├── ValidateSqlRequest.java
│       ├── ValidateSqlResponse.java
│       └── ValidationIssue.java
├── schema/
│   ├── ColumnMetadata.java
│   ├── DatasetMetadata.java
│   ├── SchemaInitializationManager.java
│   ├── SchemaInitializationException.java
│   ├── SchemaInitializationStatus.java
│   ├── SchemaSnapshot.java
│   └── SchemaState.java
│   └── TableMetadata.java
└── support/
    └── McpHttpLoggingFilter.java
```

### Confirmed Resource and Build Files

```text
pom.xml
src/main/resources/application.yaml
src/test/java/com/texttoquery/TextToQueryApplicationTests.java
```

---

## Configuration Notes

### Current Application Properties
Defined in `src/main/resources/application.yaml`:

- `spring.ai.mcp.server.type=SYNC`
- `spring.ai.mcp.server.protocol=STREAMABLE`
- `spring.ai.mcp.server.annotation-scanner.enabled=true`

Current code still exposes transitional BigQuery-oriented properties:
- `text-to-query.bigquery.project-id`
- `text-to-query.bigquery.location`
- `text-to-query.bigquery.datasets`
- `text-to-query.bigquery.dry-run-enabled`
- `text-to-query.bigquery.fully-qualified-names-required`

Current code still exposes transitional execution properties:
- `text-to-query.execution.max-rows`
- `text-to-query.execution.max-cell-chars`
- `text-to-query.execution.require-limit`

- `text-to-query.audit.log-sql-text`
- `text-to-query.audit.include-job-metadata`

These names are no longer aligned with the intended product direction and should be refactored in a future milestone.

### Current Port Assumption
- Default Spring Boot port is in use: `8080`
- No custom `server.port` is currently configured

---

## Behavioral Constraints For Future Work

1. Keep the project focused on **metadata-backed Hive-style query guidance**.
2. Keep the server **model-agnostic**.
3. Keep MCP tools **deterministic and typed**.
4. Preserve the **two-phase** design:
   - schema understanding / metadata preparation
   - query-time request handling
5. Enforce **read-only query policy**.
6. Re-validate SQL whenever the server returns a “valid” result.
7. Keep exposed schema/table scope **allowlist-based** from configuration and/or metadata ingestion rules.
8. Prefer **Hive/HiveQL-like** guidance and validation behavior:
   - qualified table guidance when appropriate
   - date/partition filter guidance
   - explicit-column guidance over `SELECT *`
   - validation for practical query-shape risks
9. Avoid overengineering in v1:
   - no embeddings
   - no semantic/vector search
   - no broad SQL transpilation layer
   - no speculative join inference system beyond lightweight heuristics
   - no execution engine integration in v1
10. Do not assume joins are a primary use case; prefer focused single-table or very simple query guidance unless the user explicitly expands scope.

---

## Validation Expectations

Before saying something works, try to validate it with one of these:

- `./mvnw test`
- `./mvnw spring-boot:run`
- MCP Inspector against `http://localhost:8080/mcp`
- `curl` against the relevant endpoint when appropriate

If something was not validated, say so clearly.
