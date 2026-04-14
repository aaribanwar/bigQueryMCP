package com.texttoquery.model.status;

public record SchemaStatusResponse(
    String state,
    String message,
    boolean ready
) {
}
