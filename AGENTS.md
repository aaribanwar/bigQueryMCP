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
- **Application style**: MCP server for BigQuery, not a REST-only service
- **MCP transport**: Spring AI MCP server over **Streamable HTTP**
- **Current MCP endpoint**: `/mcp`
- **Configuration pattern**: grouped typed properties using `@ConfigurationProperties`
- **Configuration enablement**: explicit `@EnableConfigurationProperties`
- **DTO style**: Java records
- **Dependency injection style**: constructor injection with explicit constructors
- **Logging style**: SLF4J / Logback
- **Main class**: `com.texttoquery.TextToQueryApplication`
- **Scope**: **BigQuery only**
- **Do not introduce**: multi-datasource registries, backend switching, client-provided database URLs, server-side LLM logic in the core path

### Current Project Intent
- This repo is a **BigQuery-only MCP server**.
- The client-side LLM generates candidate SQL.
- The server owns:
  - schema/context retrieval
  - deterministic query guidance/context
  - SQL validation
  - safe execution
  - audit/logging
- Preferred MCP tools for v1:
  - `get_schema_status`
  - `get_query_context`
  - `validate_sql`
  - `execute_sql`

### Current Implementation Status
- MCP server bootstraps successfully.
- Spring AI MCP tool scanning is working.
- **4 MCP tools are currently registered**.
- Current transport is configured as `STREAMABLE` in `src/main/resources/application.yaml`.
- Current tool implementations are still **stubbed**.
- `SchemaInitializationManager` currently reports a stub READY state.
- BigQuery schema exploration, dry-run validation, and query execution are **not implemented yet**.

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
│   ├── SchemaInitializationManager.java
│   ├── SchemaInitializationStatus.java
│   └── SchemaState.java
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

- `text-to-query.bigquery.project-id`
- `text-to-query.bigquery.location`
- `text-to-query.bigquery.datasets`
- `text-to-query.bigquery.dry-run-enabled`
- `text-to-query.bigquery.fully-qualified-names-required`

- `text-to-query.execution.max-rows`
- `text-to-query.execution.max-cell-chars`
- `text-to-query.execution.require-limit`

- `text-to-query.audit.log-sql-text`
- `text-to-query.audit.include-job-metadata`

### Current Port Assumption
- Default Spring Boot port is in use: `8080`
- No custom `server.port` is currently configured

---

## Behavioral Constraints For Future Work

1. Keep the project **BigQuery only**.
2. Keep the server **model-agnostic**.
3. Keep MCP tools **deterministic and typed**.
4. Preserve the **two-phase** design:
   - schema understanding / metadata preparation
   - query-time request handling
5. Enforce **read-only query policy**.
6. Re-validate SQL immediately before execution.
7. Keep dataset scope **allowlist-based** from configuration.
8. Prefer BigQuery-native mechanisms where practical:
   - `INFORMATION_SCHEMA`
   - fully-qualified table guidance
   - dry-run validation
   - normalized execution metadata
9. Avoid overengineering in v1:
   - no embeddings
   - no semantic/vector search
   - no broad SQL transpilation layer
   - no speculative join inference system beyond lightweight heuristics

---

## Validation Expectations

Before saying something works, try to validate it with one of these:

- `./mvnw test`
- `./mvnw spring-boot:run`
- MCP Inspector against `http://localhost:8080/mcp`
- `curl` against the relevant endpoint when appropriate

If something was not validated, say so clearly.
