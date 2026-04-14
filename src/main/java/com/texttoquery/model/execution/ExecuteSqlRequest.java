package com.texttoquery.model.execution;

import jakarta.validation.constraints.NotBlank;

public record ExecuteSqlRequest(
    @NotBlank String sql
) {
}
