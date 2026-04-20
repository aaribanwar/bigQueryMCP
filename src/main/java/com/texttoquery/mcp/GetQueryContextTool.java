package com.texttoquery.mcp;

import com.texttoquery.model.query.QueryContextRequest;
import com.texttoquery.model.query.QueryContextResponse;
import com.texttoquery.query.QueryContextService;
import jakarta.validation.Valid;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

@Component
public class GetQueryContextTool {

  private final QueryContextService queryContextService;

  public GetQueryContextTool(
      QueryContextService queryContextService
  ) {
    this.queryContextService = queryContextService;
  }

  @McpTool(name = "get_query_context", description = "Return deterministic Hive-style schema guidance for a question")
  public QueryContextResponse getQueryContext(
      @Valid @McpToolParam(description = "Question plus optional table hints and maxTables") QueryContextRequest request
  ) {
    return queryContextService.getQueryContext(request);
  }
}
