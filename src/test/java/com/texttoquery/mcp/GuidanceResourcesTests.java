package com.texttoquery.mcp;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.texttoquery.resource.ResourceContentFactory;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

class GuidanceResourcesTests {

  private final GuidanceResources resources = new GuidanceResources(new ResourceContentFactory(), new ObjectMapper());

  @Test
  void hiveConventionsResourceContainsExpectedRules() {
    String view = resources.hiveQueryConventions();

    assertTrue(view.contains("explicit-columns"));
    assertTrue(view.contains("SELECT req_id, req_timestamp"));
  }

  @Test
  void bigRed3CaveatsResourceSeparatesUnverifiedItems() {
    String view = resources.bigRed3PlatformCaveats();

    assertTrue(view.contains("query-guards"));
    assertTrue(view.contains("unverifiedItems"));
  }

  @Test
  void validationPolicyResourceDescribesWarningsAndErrors() {
    String view = resources.validationPolicy();

    assertTrue(view.contains("error-unknown-table"));
    assertTrue(view.contains("warn-select-star"));
  }
}
