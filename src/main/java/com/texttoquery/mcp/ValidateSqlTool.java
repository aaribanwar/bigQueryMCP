package com.texttoquery.mcp;

import com.texttoquery.model.validation.ValidateSqlRequest;
import com.texttoquery.model.validation.ValidateSqlResponse;
import com.texttoquery.validation.HiveSqlValidator;
import jakarta.validation.Valid;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

@Component
public class ValidateSqlTool {

  private final HiveSqlValidator hiveSqlValidator;

  public ValidateSqlTool(HiveSqlValidator hiveSqlValidator) {
    this.hiveSqlValidator = hiveSqlValidator;
  }

  @McpTool(name = "validate_sql", description = "Validate Hive-style SQL against read-only policy")
  public ValidateSqlResponse validateSql(
      @Valid @McpToolParam(description = "SQL statement to validate") ValidateSqlRequest request
  ) {
    return hiveSqlValidator.validate(request.sql());
  }
}
