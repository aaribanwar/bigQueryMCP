package com.texttoquery.mcp;

import com.texttoquery.model.validation.ValidateSqlRequest;
import com.texttoquery.model.validation.ValidateSqlResponse;
import com.texttoquery.model.validation.ValidationIssue;
import jakarta.validation.Valid;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

@Component
public class ValidateSqlTool {

  @McpTool(name = "validate_sql", description = "Validate BigQuery SQL against read-only policy")
  public ValidateSqlResponse validateSql(
      @Valid @McpToolParam(description = "SQL statement to validate") ValidateSqlRequest request
  ) {
    String sql = request.sql().trim();
    String normalized = sql.toLowerCase(Locale.ROOT);
    List<ValidationIssue> issues = new ArrayList<>();

    if (!(normalized.startsWith("select") || normalized.startsWith("with"))) {
      issues.add(new ValidationIssue("READ_ONLY_POLICY", "Only SELECT and WITH ... SELECT queries are allowed", "ERROR"));
    }

    for (String banned : List.of("insert ", "update ", "delete ", "merge ", "drop ", "alter ", "create ", "truncate ", "call ")) {
      if (normalized.contains(banned)) {
        issues.add(new ValidationIssue("DISALLOWED_STATEMENT", "Query contains disallowed keyword: " + banned.trim(), "ERROR"));
      }
    }

    if (sql.contains(";")) {
      issues.add(new ValidationIssue("MULTI_STATEMENT_NOT_ALLOWED", "Semicolons are not allowed in v1 validation path", "ERROR"));
    }

    return new ValidateSqlResponse(
        issues.isEmpty(),
        List.copyOf(issues),
        List.of("Stub validator only; BigQuery dry-run validation not implemented yet")
    );
  }
}
