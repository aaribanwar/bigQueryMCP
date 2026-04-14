package com.texttoquery.model.validation;

public record ValidationIssue(
    String code,
    String message,
    String severity
) {
}
