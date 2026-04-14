package com.texttoquery.schema;

public record SchemaInitializationStatus(
    SchemaState state,
    String message
) {
}
