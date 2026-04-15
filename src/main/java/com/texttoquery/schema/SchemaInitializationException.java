package com.texttoquery.schema;

public class SchemaInitializationException extends RuntimeException {

  public SchemaInitializationException(String message) {
    super(message);
  }

  public SchemaInitializationException(String message, Throwable cause) {
    super(message, cause);
  }
}
