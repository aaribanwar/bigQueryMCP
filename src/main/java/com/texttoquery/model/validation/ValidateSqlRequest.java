package com.texttoquery.model.validation;

import jakarta.validation.constraints.NotBlank;

public record ValidateSqlRequest(
    @NotBlank String sql
) {
}
