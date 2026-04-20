package com.texttoquery.resource;

import com.texttoquery.schema.ColumnMetadata;
import com.texttoquery.schema.DatasetMetadata;
import com.texttoquery.schema.SchemaSnapshot;
import com.texttoquery.schema.TableMetadata;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class ResourceContentFactory {

  public SchemaSnapshotResourceView schemaSnapshot(SchemaSnapshot snapshot) {
    List<TableSchemaResourceView> tables = snapshot.datasets().stream()
        .map(DatasetMetadata::tables)
        .flatMap(List::stream)
        .map(this::tableSchema)
        .toList();
    return new SchemaSnapshotResourceView(
        snapshot.metadataSource(),
        snapshot.environment(),
        snapshot.ready(),
        snapshot.builtAt(),
        snapshot.datasetCount(),
        snapshot.tableCount(),
        tables
    );
  }

  public TableSchemaResourceView tableSchema(TableMetadata table) {
    return new TableSchemaResourceView(
        table.tableName(),
        table.description(),
        table.tableType(),
        List.copyOf(table.partitionColumns()),
        List.copyOf(table.timestampColumns()),
        table.columns().stream().map(this::columnView).toList(),
        tableNotes(table)
    );
  }

  public GuidanceResourceView hiveQueryConventions() {
    return new GuidanceResourceView(
        "Hive Query Conventions",
        "Stable query-writing guidance for schema-grounded HiveQL generation in this MCP server.",
        List.of(
            new GuidanceRuleView("read-only", "Only read-only SELECT or WITH ... SELECT queries are allowed.", "ERROR", "generic-hive", true),
            new GuidanceRuleView("qualified-table", "Use fully qualified database.table names when appropriate.", "INFO", "generic-hive", true),
            new GuidanceRuleView("partition-filter", "Prefer filtering on partition columns when available.", "WARN", "generic-hive", true),
            new GuidanceRuleView("explicit-columns", "Prefer explicit column lists over SELECT *.", "WARN", "generic-hive", true),
            new GuidanceRuleView("limit-exploration", "Use LIMIT for exploratory queries when appropriate.", "INFO", "generic-hive", false)
        ),
        List.of(
            "SELECT req_id, req_timestamp FROM stg_ratp_fnd.ss_ad_request_external WHERE dt = '2026-04-01'",
            "SELECT req_search_term, count(*) FROM stg_ratp_fnd.ss_ad_request_external WHERE dt = '2026-04-01' GROUP BY req_search_term"
        ),
        List.of("Using LIMIT for exploration is recommended but not currently enforced by the validator."),
        "Local repo guidance and current MCP validation/query-context behavior"
    );
  }

  public GuidanceResourceView bigRed3PlatformCaveats() {
    return new GuidanceResourceView(
        "bigRED3 Platform Caveats",
        "Target bigRED3 operational guidance relevant to writing safe, efficient HiveQL.",
        List.of(
            new GuidanceRuleView("partition-scan", "Partitioned tables should be queried with partition filters to avoid large scans.", "WARN", "bigred3", true),
            new GuidanceRuleView("default-settings", "Use stock/default Hive settings on bigRED3 unless troubleshooting or tuning a known issue.", "INFO", "bigred3", true),
            new GuidanceRuleView("query-guards", "bigRED3 enforces query guards on read/write volume, elapsed time, and launched tasks.", "WARN", "bigred3", true),
            new GuidanceRuleView("materialized-views", "Materialized views are not permitted on bigRED3.", "ERROR", "bigred3", true),
            new GuidanceRuleView("cte-memory", "Large WITH/CTE chains may create memory pressure; temporary tables may be safer in some cases.", "WARN", "bigred3", true)
        ),
        List.of(
            "Guard examples from Gyde: HDFS bytes read/written 100 TB, elapsed time 24h on Tez / 10m on LLAP, launched tasks 400 on LLAP.",
            "Known troubleshooting settings may be needed for some LIKE, stats, or vectorization issues."
        ),
        List.of(
            "Target-specific join conventions are not clearly documented.",
            "Preference for curated views versus raw tables is not confirmed beyond materialized views being disallowed.",
            "Additional session settings approved for automated clients are unverified."
        ),
        "Gyde research plus local architecture notes"
    );
  }

  public GuidanceResourceView validationPolicy() {
    return new GuidanceResourceView(
        "Validation Policy",
        "Current deterministic validator behavior for Hive-style SQL in this MCP server.",
        List.of(
            new GuidanceRuleView("error-read-only", "Reject statements that do not start with SELECT or WITH.", "ERROR", "validator-policy", true),
            new GuidanceRuleView("error-banned-keywords", "Reject disallowed statements such as INSERT, UPDATE, DELETE, DROP, ALTER, CREATE, TRUNCATE, CALL, and SET.", "ERROR", "validator-policy", true),
            new GuidanceRuleView("error-multi-statement", "Reject semicolon-delimited multi-statement queries.", "ERROR", "validator-policy", true),
            new GuidanceRuleView("error-unknown-table", "Reject references to tables outside the approved schema snapshot.", "ERROR", "validator-policy", true),
            new GuidanceRuleView("warn-partition-filter", "Warn when a partitioned table is queried without a partition filter.", "WARN", "validator-policy", true),
            new GuidanceRuleView("warn-select-star", "Warn when SELECT * is used.", "WARN", "validator-policy", true),
            new GuidanceRuleView("warn-schema-not-ready", "Warn when schema-backed validation cannot be completed because schema is not ready.", "WARN", "validator-policy", true)
        ),
        List.of(
            "Unknown tables are invalid.",
            "Missing partition filters and SELECT * currently remain valid with warnings."
        ),
        List.of(
            "Column-level semantic validation is not fully implemented.",
            "Validation is lexical and snapshot-aware, not a full Hive parser."
        ),
        "Current HiveSqlValidator and SchemaAwareValidationService behavior"
    );
  }

  private ResourceColumnView columnView(ColumnMetadata column) {
    return new ResourceColumnView(column.name(), column.dataType(), column.description());
  }

  private List<String> tableNotes(TableMetadata table) {
    List<String> notes = new java.util.ArrayList<>();
    notes.add(String.format(Locale.ROOT, "Use qualified table name %s", table.tableName()));
    if (!table.partitionColumns().isEmpty()) {
      notes.add(String.format(Locale.ROOT, "Prefer filtering on partition columns %s", String.join(", ", table.partitionColumns())));
    }
    if (!table.timestampColumns().isEmpty()) {
      notes.add(String.format(Locale.ROOT, "Timestamp/date columns: %s", String.join(", ", table.timestampColumns())));
    }
    if (table.columns().size() > 6) {
      notes.add("Prefer explicit column lists over SELECT * for this table");
    }
    return List.copyOf(notes);
  }
}
