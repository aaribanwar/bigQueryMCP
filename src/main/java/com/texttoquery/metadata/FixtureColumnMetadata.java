package com.texttoquery.metadata;

public record FixtureColumnMetadata(
    int col,
    String fieldname,
    String fieldtype,
    String fielddescription
) {
}
