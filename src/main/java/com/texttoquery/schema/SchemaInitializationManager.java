package com.texttoquery.schema;

import jakarta.annotation.PostConstruct;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.stereotype.Service;

@Service
public class SchemaInitializationManager {

  private final AtomicReference<SchemaInitializationStatus> status =
      new AtomicReference<>(new SchemaInitializationStatus(SchemaState.IDLE, "Schema not initialized"));

  @PostConstruct
  void initialize() {
    status.set(new SchemaInitializationStatus(
        SchemaState.READY,
        "Schema initialization stub complete; metadata loading not implemented yet"
    ));
  }

  public SchemaInitializationStatus currentStatus() {
    return status.get();
  }

  public boolean isReady() {
    return status.get().state() == SchemaState.READY;
  }
}
