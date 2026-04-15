package com.texttoquery.mcp;

import com.texttoquery.config.ExecutionPolicyProperties;
import com.texttoquery.model.execution.ExecuteSqlRequest;
import com.texttoquery.model.execution.ExecuteSqlResponse;
import com.texttoquery.model.execution.ExecutionMetadata;
import com.texttoquery.model.validation.ValidateSqlRequest;
import com.texttoquery.model.validation.ValidateSqlResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

@Component
public class ExecuteSqlTool {

  private final ValidateSqlTool validateSqlTool;
  private final ExecutionPolicyProperties executionPolicyProperties;

  public ExecuteSqlTool(ValidateSqlTool validateSqlTool, ExecutionPolicyProperties executionPolicyProperties) {
    this.validateSqlTool = validateSqlTool;
    this.executionPolicyProperties = executionPolicyProperties;
  }

  @McpTool(name = "execute_sql", description = "Transitional stub tool; execution is not part of the preferred v1 workflow")
  public ExecuteSqlResponse executeSql(
      @Valid @McpToolParam(description = "SQL statement to execute") ExecuteSqlRequest request
  ) {
    ValidateSqlResponse validation = validateSqlTool.validateSql(new ValidateSqlRequest(request.sql()));
    if (!validation.valid()) {
      return new ExecuteSqlResponse(
          "validation_error",
          List.of(),
          List.of(),
          new ExecutionMetadata(null, null, null, 0, false, 0L),
          List.of("Execution blocked because validation failed")
      );
    }

    return new ExecuteSqlResponse(
        "stub",
        List.of(),
        List.of(Map.of("message", "Execution stub only; users should copy the validated SQL into the query engine manually")),
        new ExecutionMetadata(null, null, null, 1, false, 0L),
        List.of(
            "SQL passed stub validation",
            "Execution policy maxRows=" + executionPolicyProperties.maxRows(),
            "Execution is not part of the preferred v1 workflow"
        )
    );
  }
}
