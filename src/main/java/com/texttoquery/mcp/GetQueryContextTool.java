package com.texttoquery.mcp;

import com.texttoquery.config.BigQueryProperties;
import com.texttoquery.model.query.QueryContextRequest;
import com.texttoquery.model.query.QueryContextResponse;
import com.texttoquery.model.query.RelevantColumn;
import com.texttoquery.model.query.RelevantTable;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

@Component
public class GetQueryContextTool {

  private final BigQueryProperties bigQueryProperties;

  public GetQueryContextTool(BigQueryProperties bigQueryProperties) {
    this.bigQueryProperties = bigQueryProperties;
  }

  @McpTool(name = "get_query_context", description = "Return deterministic BigQuery schema guidance for a question")
  public QueryContextResponse getQueryContext(
      @Valid @McpToolParam(description = "Question plus optional dataset hints and maxTables") QueryContextRequest request
  ) {
    List<String> datasets = request.preferredDatasets() == null || request.preferredDatasets().isEmpty()
        ? bigQueryProperties.datasets()
        : request.preferredDatasets();

    return new QueryContextResponse(
        bigQueryProperties.projectId(),
        datasets,
        bigQueryProperties.fullyQualifiedNamesRequired(),
        datasets.stream().limit(3).map(dataset -> bigQueryProperties.projectId() + "." + dataset + ".example_table").toList(),
        List.of(new RelevantTable("example_table", "Stub context only; schema exploration not implemented yet")),
        List.of(new RelevantColumn("example_table", "example_column", "STRING", "Stub relevant column")),
        List.of(),
        List.of(),
        List.of("Context is currently stubbed until BigQuery schema exploration is implemented"),
        List.of(
            "Use fully qualified table names when generating BigQuery SQL",
            "This tool currently returns placeholder schema guidance only"
        )
    );
  }
}
