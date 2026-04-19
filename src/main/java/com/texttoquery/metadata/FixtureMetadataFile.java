package com.texttoquery.metadata;

import java.util.List;

public record FixtureMetadataFile(
    List<FixtureTableMetadata> tables
) {
}
