package com.texttoquery.model.validation;

import java.util.List;

public record ValidateSqlResponse(
    boolean valid,
    List<ValidationIssue> issues,
    List<String> notes
) {
}
