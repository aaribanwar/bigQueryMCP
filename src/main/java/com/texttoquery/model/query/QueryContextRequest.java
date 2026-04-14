package com.texttoquery.model.query;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.util.List;

public record QueryContextRequest(
    @NotBlank String question,
    List<String> preferredDatasets,
    @Min(1) @Max(25) Integer maxTables
) {
}
