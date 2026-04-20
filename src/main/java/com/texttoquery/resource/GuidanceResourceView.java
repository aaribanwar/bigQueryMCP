package com.texttoquery.resource;

import java.util.List;

public record GuidanceResourceView(
    String title,
    String summary,
    List<GuidanceRuleView> rules,
    List<String> examples,
    List<String> unverifiedItems,
    String provenance
) {
}
