package com.texttoquery.mcp;

import com.texttoquery.resource.GuidanceResourceView;
import com.texttoquery.resource.ResourceContentFactory;
import tools.jackson.databind.ObjectMapper;
import org.springframework.ai.mcp.annotation.McpResource;
import org.springframework.stereotype.Component;

@Component
public class GuidanceResources {

  private final ResourceContentFactory resourceContentFactory;
  private final ObjectMapper objectMapper;

  public GuidanceResources(ResourceContentFactory resourceContentFactory, ObjectMapper objectMapper) {
    this.resourceContentFactory = resourceContentFactory;
    this.objectMapper = objectMapper;
  }

  @McpResource(
      name = "hive_query_conventions",
      title = "Hive Query Conventions",
      uri = "guidance://hive-query-conventions",
      description = "Stable Hive/HiveQL query-writing guidance for the MCP client",
      mimeType = "application/json"
  )
  public String hiveQueryConventions() {
    return toJson(resourceContentFactory.hiveQueryConventions());
  }

  @McpResource(
      name = "bigred3_platform_caveats",
      title = "bigRED3 Platform Caveats",
      uri = "guidance://bigred3-platform-caveats",
      description = "Target bigRED3-specific operating guidance and caveats relevant to query writing",
      mimeType = "application/json"
  )
  public String bigRed3PlatformCaveats() {
    return toJson(resourceContentFactory.bigRed3PlatformCaveats());
  }

  @McpResource(
      name = "validation_policy",
      title = "Validation Policy",
      uri = "guidance://validation-policy",
      description = "Current deterministic validation policy implemented by the MCP server",
      mimeType = "application/json"
  )
  public String validationPolicy() {
    return toJson(resourceContentFactory.validationPolicy());
  }

  private String toJson(GuidanceResourceView guidanceResourceView) {
    try {
      return objectMapper.writeValueAsString(guidanceResourceView);
    }
    catch (Exception exception) {
      throw new IllegalStateException("Failed to serialize guidance resource", exception);
    }
  }
}
