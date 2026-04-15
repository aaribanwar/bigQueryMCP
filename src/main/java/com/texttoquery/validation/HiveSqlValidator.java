package com.texttoquery.validation;

import com.texttoquery.model.validation.ValidateSqlResponse;
import com.texttoquery.model.validation.ValidationIssue;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;

@Service
public class HiveSqlValidator {

  public ValidateSqlResponse validate(String sql) {
    String trimmed = sql.trim();
    String normalized = trimmed.toLowerCase(Locale.ROOT);
    List<ValidationIssue> issues = new ArrayList<>();

    if (!(normalized.startsWith("select") || normalized.startsWith("with"))) {
      issues.add(new ValidationIssue("READ_ONLY_POLICY", "Only SELECT and WITH ... SELECT queries are allowed", "ERROR"));
    }

    for (String banned : List.of("insert ", "update ", "delete ", "merge ", "drop ", "alter ", "create ", "truncate ", "call ", "set ")) {
      if (normalized.contains(banned)) {
        issues.add(new ValidationIssue("DISALLOWED_STATEMENT", "Query contains disallowed keyword: " + banned.trim(), "ERROR"));
      }
    }

    if (trimmed.contains(";")) {
      issues.add(new ValidationIssue("MULTI_STATEMENT_NOT_ALLOWED", "Semicolons are not allowed in v1 validation path", "ERROR"));
    }

    return new ValidateSqlResponse(
        issues.isEmpty(),
        List.copyOf(issues),
        List.of("Stub validator only; Hive-style semantic validation is not implemented yet")
    );
  }
}
