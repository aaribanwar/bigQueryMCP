# MCP Server Contract

## 1. Overview
- **Server name:** `text-to-query`
- **Owner/team:** TBD / Unverified
- **Purpose:** Provide deterministic, schema-grounded Hive-style query guidance and validation for a small approved analytical schema exposed through MCP tools.
- **Non-goals:**
  - server-side natural-language-to-SQL generation
  - broad warehouse execution in v1
  - client-provided database URLs or backend switching
  - non-deterministic tool behavior
- **Intended clients:** MCP-compatible clients and LLM orchestration clients that need schema context and SQL validation help.
- **Transport(s):** streamable-http
- **Auth model:** TBD / Unverified
- **Data classification:** Likely internal analytical metadata and SQL guidance; exact classification TBD / Unverified

## 2. Protocol compatibility
- **Supported MCP protocol versions:** TBD / Unverified from repo docs alone
- **Default/preferred version:** Spring AI MCP over Streamable HTTP; exact protocol version TBD / Unverified
- **Backward-compatibility policy:** No formal versioning policy documented yet; preserve current tool contract unless explicitly changed
- **Initialization requirements:** Server must initialize a `SchemaSnapshot`; tools may return not-ready behavior if schema initialization has not succeeded
- **Required client capabilities:** Tool invocation support
- **Required server capabilities:** Tool registration and invocation over Streamable HTTP

## 3. Capability matrix
| Capability | Status | Notes |
|------------|--------|-------|
| tools | stable | Four tools are currently registered: `get_schema_status`, `get_query_context`, `validate_sql`, `execute_sql` |
| resources | experimental | Resource support is now implemented for schema and guidance URIs; payloads may still evolve as the metadata source matures |
| prompts | experimental | No MCP prompts are currently implemented |

## 4. Tool contracts

### Tool: `get_schema_status`
- **Name:** `get_schema_status`
- **Title:** Get schema status
- **Description:** Return schema initialization readiness status
- **Input schema:** none
- **Output schema:**
  - `state: string`
  - `message: string`
  - `ready: boolean`
  - `startedAt: instant | null`
  - `completedAt: instant | null`
  - `errorCode: string | null`
  - `datasetCount: int`
  - `tableCount: int`
- **Side effects:** none
- **Idempotency:** yes
- **Timeouts:** no explicit timeout documented
- **Failure modes:**
  - returns lifecycle failure information if schema initialization failed
- **Approval / human-in-the-loop requirement:** none
- **Example request:** `{}`
- **Example response:**
```json
{
  "state": "READY",
  "message": "Schema initialization completed",
  "ready": true,
  "startedAt": "2026-04-20T06:30:00Z",
  "completedAt": "2026-04-20T06:30:01Z",
  "errorCode": null,
  "datasetCount": 1,
  "tableCount": 1
}
```

### Tool: `get_query_context`
- **Name:** `get_query_context`
- **Title:** Get query context
- **Description:** Return deterministic Hive-style schema guidance for a question
- **Input schema:**
  - `question: string` (required, non-blank)
  - `preferredTables: string[] | null`
  - `maxTables: integer | null` (`1..25`)
- **Output schema:**
  - `defaultProjectId: string`
  - `allowedDatasets: string[]`
  - `fullyQualifiedNamesRequired: boolean`
  - `exampleQualifiedTableNames: string[]`
  - `relevantTables: { tableName: string, reason: string }[]`
  - `relevantColumns: { tableName: string, columnName: string, dataType: string, reason: string }[]`
  - `partitionColumns: string[]`
  - `timestampColumns: string[]`
  - `ambiguityWarnings: string[]`
  - `notes: string[]`
- **Side effects:** none
- **Idempotency:** yes
- **Timeouts:** no explicit timeout documented
- **Failure modes:**
  - returns `SCHEMA_NOT_READY` warning if the schema snapshot is not available
  - may return no matching tables if requested tables are outside approved scope
- **Approval / human-in-the-loop requirement:** none
- **Example request:**
```json
{
  "question": "Show ad requests by day",
  "preferredTables": ["stg_ratp_fnd.ss_ad_request_external"],
  "maxTables": 1
}
```
- **Example response:**
```json
{
  "defaultProjectId": "dev",
  "allowedDatasets": ["stg_ratp_fnd.ss_ad_request_external"],
  "fullyQualifiedNamesRequired": true,
  "exampleQualifiedTableNames": ["stg_ratp_fnd.ss_ad_request_external"],
  "relevantTables": [
    {
      "tableName": "stg_ratp_fnd.ss_ad_request_external",
      "reason": "Ad request records with request, response, and request-timing related fields."
    }
  ],
  "relevantColumns": [
    {
      "tableName": "stg_ratp_fnd.ss_ad_request_external",
      "columnName": "dt",
      "dataType": "string",
      "reason": "Partition column; prefer filtering on this column"
    }
  ],
  "partitionColumns": ["dt"],
  "timestampColumns": ["req_timestamp", "res_timestamp"],
  "ambiguityWarnings": [],
  "notes": [
    "Context currently comes from local fixture metadata until metadata API integration is implemented",
    "Use fully qualified Hive-style table names when appropriate",
    "Prefer filtering on partition/date columns when available"
  ]
}
```

### Tool: `validate_sql`
- **Name:** `validate_sql`
- **Title:** Validate SQL
- **Description:** Validate Hive-style SQL against read-only policy
- **Input schema:**
  - `sql: string` (required, non-blank)
- **Output schema:**
  - `valid: boolean`
  - `issues: { code: string, message: string, severity: string }[]`
  - `notes: string[]`
- **Side effects:** none
- **Idempotency:** yes
- **Timeouts:** no explicit timeout documented
- **Failure modes:**
  - `READ_ONLY_POLICY` for non-SELECT / non-WITH query shapes
  - `DISALLOWED_STATEMENT` for banned keywords such as `INSERT`, `DROP`, `UPDATE`, etc.
  - `MULTI_STATEMENT_NOT_ALLOWED` for semicolon-delimited statements
  - `UNKNOWN_TABLE` when referenced tables are outside the approved schema snapshot
  - `MISSING_PARTITION_FILTER` warning for partitioned tables queried without partition filter
  - `SELECT_STAR` warning when `SELECT *` is used
  - `SCHEMA_NOT_READY` warning if metadata-backed validation cannot be completed
- **Approval / human-in-the-loop requirement:** none
- **Example request:**
```json
{
  "sql": "SELECT req_id FROM stg_ratp_fnd.ss_ad_request_external WHERE dt = '2026-04-01'"
}
```
- **Example response:**
```json
{
  "valid": true,
  "issues": [],
  "notes": [
    "Validation includes deterministic read-only policy checks and fixture-backed schema checks",
    "Hive-style semantic validation remains lightweight and snapshot-aware in v1"
  ]
}
```

### Tool: `execute_sql`
- **Name:** `execute_sql`
- **Title:** Execute SQL (transitional)
- **Description:** Transitional stub tool; execution is not part of the preferred v1 workflow
- **Input schema:**
  - `sql: string` (required, non-blank)
- **Output schema:**
  - `status: string`
  - `columns: { name: string, type: string }[]`
  - `rows: object[]`
  - `execution: { jobId: string | null, bytesProcessed: long | null, bytesBilled: long | null, rowCount: int | null, truncated: boolean, durationMs: long | null }`
  - `notes: string[]`
- **Side effects:** none in current implementation; does not execute against a real engine
- **Idempotency:** yes in current stub implementation
- **Timeouts:** no explicit timeout documented
- **Failure modes:**
  - returns `validation_error` status if validation fails
  - otherwise returns stub response and guidance to run SQL manually in the real engine
- **Approval / human-in-the-loop requirement:** user manually runs final SQL in the real query engine
- **Example request:**
```json
{
  "sql": "SELECT req_id FROM stg_ratp_fnd.ss_ad_request_external WHERE dt = '2026-04-01'"
}
```
- **Example response:**
```json
{
  "status": "stub",
  "columns": [],
  "rows": [
    {
      "message": "Execution stub only; users should copy the validated SQL into the query engine manually"
    }
  ],
  "execution": {
    "jobId": null,
    "bytesProcessed": null,
    "bytesBilled": null,
    "rowCount": 1,
    "truncated": false,
    "durationMs": 0
  },
  "notes": [
    "SQL passed stub validation",
    "Execution policy maxRows=100",
    "Execution is not part of the preferred v1 workflow"
  ]
}
```

## 5. Resource contracts

### Resource: `schema://snapshot`
- **URI pattern:** `schema://snapshot`
- **Title:** Schema Snapshot
- **Description:** Current approved schema snapshot used by the MCP server
- **MIME type:** `application/json`
- **Retrieval method:** MCP resource read
- **Subscription support:** not implemented
- **List-changed support:** not implemented
- **Caching / freshness rules:** reflects the current in-memory `SchemaSnapshot`; freshness is tied to application startup / future refresh lifecycle
- **Example URI:** `schema://snapshot`
- **Example payload:**
```json
{
  "metadataSource": "https://metadata.example",
  "environment": "dev",
  "ready": true,
  "builtAt": "2026-04-20T06:30:01Z",
  "datasetCount": 1,
  "tableCount": 1,
  "tables": [
    {
      "tableName": "stg_ratp_fnd.ss_ad_request_external",
      "description": "Ad request records with request, response, and request-timing related fields.",
      "tableType": "EXTERNAL_TABLE",
      "partitionColumns": ["dt"],
      "timestampColumns": ["req_timestamp", "res_timestamp"],
      "columns": [
        {
          "name": "req_id",
          "dataType": "string",
          "description": "Unique identifier for the request"
        }
      ],
      "notes": [
        "Use qualified table name stg_ratp_fnd.ss_ad_request_external",
        "Prefer filtering on partition columns dt"
      ]
    }
  ]
}
```

### Resource: `schema://tables/{tableName}`
- **URI pattern:** `schema://tables/{tableName}`
- **Title:** Table Schema
- **Description:** Schema details for one approved table
- **MIME type:** `application/json`
- **Retrieval method:** MCP resource read with URI variable `tableName`
- **Subscription support:** not implemented
- **List-changed support:** not implemented
- **Caching / freshness rules:** reflects the current in-memory `SchemaSnapshot`
- **Example URI:** `schema://tables/stg_ratp_fnd.ss_ad_request_external`
- **Example payload:**
```json
{
  "tableName": "stg_ratp_fnd.ss_ad_request_external",
  "description": "Ad request records with request, response, and request-timing related fields.",
  "tableType": "EXTERNAL_TABLE",
  "partitionColumns": ["dt"],
  "timestampColumns": ["req_timestamp", "res_timestamp"],
  "columns": [
    {
      "name": "dt",
      "dataType": "date",
      "description": "Partition date in yyyy-mm-dd format"
    }
  ],
  "notes": [
    "Use qualified table name stg_ratp_fnd.ss_ad_request_external",
    "Prefer filtering on partition columns dt"
  ]
}
```

### Resource: `guidance://hive-query-conventions`
- **URI pattern:** `guidance://hive-query-conventions`
- **Title:** Hive Query Conventions
- **Description:** Stable Hive/HiveQL query-writing guidance for the MCP client
- **MIME type:** `application/json`
- **Retrieval method:** MCP resource read
- **Subscription support:** not implemented
- **List-changed support:** not implemented
- **Caching / freshness rules:** static guidance, updated only by application release / config change
- **Example URI:** `guidance://hive-query-conventions`
- **Example payload:**
```json
{
  "title": "Hive Query Conventions",
  "summary": "Stable query-writing guidance for schema-grounded HiveQL generation in this MCP server.",
  "rules": [
    {
      "id": "explicit-columns",
      "statement": "Prefer explicit column lists over SELECT *.",
      "severity": "WARN",
      "scope": "generic-hive",
      "verified": true
    }
  ],
  "examples": [
    "SELECT req_id, req_timestamp FROM stg_ratp_fnd.ss_ad_request_external WHERE dt = '2026-04-01'"
  ],
  "unverifiedItems": [
    "Using LIMIT for exploration is recommended but not currently enforced by the validator."
  ],
  "provenance": "Local repo guidance and current MCP validation/query-context behavior"
}
```

### Resource: `guidance://bigred3-platform-caveats`
- **URI pattern:** `guidance://bigred3-platform-caveats`
- **Title:** bigRED3 Platform Caveats
- **Description:** Target bigRED3-specific operating guidance and caveats relevant to query writing
- **MIME type:** `application/json`
- **Retrieval method:** MCP resource read
- **Subscription support:** not implemented
- **List-changed support:** not implemented
- **Caching / freshness rules:** curated guidance; updated by application release / documentation refresh
- **Example URI:** `guidance://bigred3-platform-caveats`
- **Example payload:**
```json
{
  "title": "bigRED3 Platform Caveats",
  "summary": "Target bigRED3 operational guidance relevant to writing safe, efficient HiveQL.",
  "rules": [
    {
      "id": "query-guards",
      "statement": "bigRED3 enforces query guards on read/write volume, elapsed time, and launched tasks.",
      "severity": "WARN",
      "scope": "bigred3",
      "verified": true
    }
  ],
  "examples": [
    "Guard examples from Gyde: HDFS bytes read/written 100 TB, elapsed time 24h on Tez / 10m on LLAP, launched tasks 400 on LLAP."
  ],
  "unverifiedItems": [
    "Target-specific join conventions are not clearly documented."
  ],
  "provenance": "Gyde research plus local architecture notes"
}
```

### Resource: `guidance://validation-policy`
- **URI pattern:** `guidance://validation-policy`
- **Title:** Validation Policy
- **Description:** Current deterministic validation policy implemented by the MCP server
- **MIME type:** `application/json`
- **Retrieval method:** MCP resource read
- **Subscription support:** not implemented
- **List-changed support:** not implemented
- **Caching / freshness rules:** updated when validator behavior changes
- **Example URI:** `guidance://validation-policy`
- **Example payload:**
```json
{
  "title": "Validation Policy",
  "summary": "Current deterministic validator behavior for Hive-style SQL in this MCP server.",
  "rules": [
    {
      "id": "error-unknown-table",
      "statement": "Reject references to tables outside the approved schema snapshot.",
      "severity": "ERROR",
      "scope": "validator-policy",
      "verified": true
    },
    {
      "id": "warn-select-star",
      "statement": "Warn when SELECT * is used.",
      "severity": "WARN",
      "scope": "validator-policy",
      "verified": true
    }
  ],
  "examples": [
    "Missing partition filters and SELECT * currently remain valid with warnings."
  ],
  "unverifiedItems": [
    "Column-level semantic validation is not fully implemented."
  ],
  "provenance": "Current HiveSqlValidator and SchemaAwareValidationService behavior"
}
```

## 6. Prompt contracts
- No MCP prompts are currently implemented.

## 7. Error model
- **Standard error codes:** No global MCP-specific error catalog documented yet
- **Validation errors:** Returned in-band through tool responses, especially `validate_sql`
- **Permission errors:** TBD / Unverified; no explicit authz layer documented in repo
- **Downstream dependency errors:** Surface primarily through schema initialization state and status fields
- **Retryability:**
  - schema-not-ready or startup dependency issues may be retryable after server recovery
  - validation failures are generally not retryable without changing the query
- **Logging / observability notes:**
  - schema initialization logs success/failure
  - MCP HTTP logging filter exists
  - structured audit service is planned but not implemented yet

## 8. Security and safety
- **Allowed operations:** deterministic schema inspection, query-context guidance, read-only SQL validation, transitional execution stub behavior
- **Disallowed operations:** non-read-only SQL, DDL/DML, multi-statement scripts, backend switching, client-provided DB URLs
- **Secrets handling:** no secrets-handling contract documented yet; auth model TBD
- **Scope boundaries:** approved table set only, currently sourced from fixture-backed metadata snapshot
- **Rate limits:** TBD / Unverified
- **Audit logging:** planned, not fully implemented yet
- **Human approval points:** final SQL execution is manual and outside the server in current v1 workflow

## 9. Change management
- **Versioning scheme:** TBD / Unverified
- **Deprecation policy:** `execute_sql` is transitional and may be deprecated later
- **Breaking-change policy:** preserve MCP tool contract unless explicitly changed
- **Migration notes:**
  - current metadata source is `src/main/resources/metadata/tables.json`
  - future migration to real metadata API/client is planned
  - request field `preferredTables` is the current contract for query-context table hints
- **Release notes link:** TBD
