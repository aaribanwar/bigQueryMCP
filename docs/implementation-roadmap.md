# Hive Guidance MCP Roadmap

## Current State
- Tracking ticket: `ATP-2810` - Text to SQL query generation
- Spring Boot 4 application boots successfully
- Spring AI MCP server is configured with Streamable HTTP
- MCP endpoint is `/mcp`
- Registered tools:
  - `get_schema_status`
  - `get_query_context`
  - `validate_sql`
  - `execute_sql`
- Current implementations are stubbed or transitional
- Schema lifecycle foundation exists and now stores a real `SchemaSnapshot`
- Current snapshot data is loaded from the local fixture file `src/main/resources/metadata/tables.json`
- Metadata is not yet loaded from the intended external API
- SQL execution is no longer the intended v1 product direction

## Current Product Direction
- Use the fixture-backed `SchemaSnapshot` as the current source of truth for the approved table set
- Help the client LLM by returning schema-grounded context from known tables, columns, partition columns, and timestamp columns
- Validate candidate SQL deterministically against read-only policy plus the known fixture-backed schema where feasible
- Treat HiveQL documentation and usage notes as guidance material for generation, not as a substitute for deterministic validation
- Do not rely on `EXPLAIN`-based validation in the current milestone plan

## Architectural Guardrails
- Metadata-backed guidance server, not a warehouse-specific execution server
- No datasource registry
- No backend switching
- No client-provided database URL
- No server-side LLM calls in the core path
- Deterministic MCP tools only
- Read-only SQL policy
- The LLM still generates candidate SQL
- The user manually runs the final SQL in the query engine
- Validation should target Hive / HiveQL-like query rules
- Scope should remain limited to a small known analytical table set where possible

## Milestone Plan

### Milestone 1
Done:
- MCP server skeleton
- typed DTOs
- stub tools
- streamable HTTP transport works with MCP Inspector

### Milestone 2
Done:
- schema lifecycle foundation
- real `SchemaSnapshot`
- thin gateway seam for future metadata ingestion
- readiness and failure modeling

### Milestone 3
- metadata API integration
- normalized snapshot loading from external metadata source
- restrict scope to the small approved table set
- snapshot population

Notes:
- This remains a future milestone
- Current milestone work should continue using `tables.json` as the metadata source until the real API/client is ready

### Milestone 4
- deterministic `QueryContextService`
- focused table/column matching for the known tables
- request-time / latency-oriented guidance
- qualification guidance
- date and partition hints
- practical query-shape notes for the LLM

Current elaboration:
- `get_query_context` should expose the existing fixture-backed schema clearly enough for the client to write queries against the approved tables
- responses should highlight qualified table names, table descriptions, important columns, partition columns, and timestamp/date columns
- guidance should prioritize practical Hive-style usage notes derived from the known metadata

### Milestone 5
- Hive-style SQL validator
- read-only policy enforcement
- scope checks against allowed tables/columns where feasible
- warnings for risky query shapes
- no joins by default unless explicitly approved as part of scope

Current elaboration:
- deterministic validation is required even if HiveQL documentation is supplied to the client
- validate candidate SQL against the fixture-backed snapshot where feasible, including known-table checks and schema-scope checks
- prefer metadata-backed warnings/errors over non-deterministic or model-only validation
- explicitly defer `EXPLAIN`-based validation for now

### Milestone 6
- refine copy/paste-ready query guidance
- optionally revisit tool surface and deprecate `execute_sql`
- improve context responses so the LLM can write valid Hive-like SQL consistently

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
2. confirm Milestone 2 is implemented but still contains transitional BigQuery-oriented names
3. do not continue BigQuery-specific implementation work
4. preserve the MCP tool contract unless explicitly changed
5. prefer small validated increments
