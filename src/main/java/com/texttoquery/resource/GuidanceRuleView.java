package com.texttoquery.resource;

public record GuidanceRuleView(
    String id,
    String statement,
    String severity,
    String scope,
    boolean verified
) {
}
