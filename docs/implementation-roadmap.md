# BigQuery MCP Roadmap

## Current State
- Spring Boot 4 application boots successfully
- Spring AI MCP server is configured with Streamable HTTP
- MCP endpoint is `/mcp`
- Registered tools:
  - `get_schema_status`
  - `get_query_context`
  - `validate_sql`
  - `execute_sql`
- Current implementations are stubbed
- No BigQuery metadata loading yet
- No dry-run validation yet
- No real query execution yet

## Architectural Guardrails
- BigQuery only
- No datasource registry
- No backend switching
- No client-provided database URL
- No server-side LLM in the core path
- Deterministic MCP tools only
- Read-only SQL policy
- Re-validate before execution
- Dataset scope must remain allowlist-based

## Milestone Plan

### Milestone 1
Done:
- MCP server skeleton
- typed DTOs
- stub tools
- streamable HTTP transport works with MCP Inspector

### Milestone 2
Next:
- schema lifecycle foundation
- real `SchemaSnapshot`
- thin `BigQueryGateway`
- readiness and failure modeling

### Milestone 3
- `BigQuerySchemaExplorer`
- `INFORMATION_SCHEMA` discovery
- dataset-scoped metadata loading
- snapshot population

### Milestone 4
- deterministic `QueryContextService`
- lexical table/column matching
- qualification guidance
- partition/date hints

### Milestone 5
- `BigQuerySqlValidator`
- read-only policy enforcement
- BigQuery dry-run validation
- scope checks where feasible

### Milestone 6
- `BigQueryQueryExecutor`
- re-validation before execution
- normalized result payloads
- BigQuery job metadata in responses

### Milestone 7
- `AuditService`
- structured logging
- configurable SQL text logging
- per-tool audit records

### Milestone 8
- tests
- cleanup
- config/documentation hardening

## Reopen Guidance
When resuming work:
1. confirm Milestone 1 is still the current completed state
2. do not skip ahead past Milestone 2
3. keep the project BigQuery-only
4. preserve the MCP tool contract unless explicitly changed
5. prefer small validated increments
