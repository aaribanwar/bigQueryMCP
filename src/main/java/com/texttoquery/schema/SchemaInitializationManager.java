package com.texttoquery.schema;

import com.texttoquery.config.MetadataApiProperties;
import com.texttoquery.metadata.MetadataGateway;
import jakarta.annotation.PostConstruct;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class SchemaInitializationManager {

  private static final Logger log = LoggerFactory.getLogger(SchemaInitializationManager.class);

  private final MetadataGateway metadataGateway;
  private final MetadataApiProperties metadataApiProperties;
  private final AtomicReference<SchemaInitializationStatus> status =
      new AtomicReference<>(new SchemaInitializationStatus(SchemaState.IDLE, "Schema not initialized", null, null, null, 0, 0));
  private final AtomicReference<SchemaSnapshot> snapshot = new AtomicReference<>();

  public SchemaInitializationManager(MetadataGateway metadataGateway, MetadataApiProperties metadataApiProperties) {
    this.metadataGateway = metadataGateway;
    this.metadataApiProperties = metadataApiProperties;
  }

  @PostConstruct
  public void initialize() {
    Instant startedAt = Instant.now();
    status.set(new SchemaInitializationStatus(
        SchemaState.INITIALIZING,
        "Schema initialization in progress",
        startedAt,
        null,
        null,
        0,
        0
    ));

    try {
      validateRequiredConfiguration();
      SchemaSnapshot loadedSnapshot = metadataGateway.loadSchemaSnapshot(metadataApiProperties);
      snapshot.set(loadedSnapshot);

      SchemaInitializationStatus readyStatus = new SchemaInitializationStatus(
          SchemaState.READY,
          "Schema initialization completed",
          startedAt,
          Instant.now(),
          null,
          loadedSnapshot.datasetCount(),
          loadedSnapshot.tableCount()
      );
      status.set(readyStatus);
      log.info(
          "Schema initialization completed: projectId={} datasetCount={} tableCount={}",
          loadedSnapshot.metadataSource(),
          loadedSnapshot.datasetCount(),
          loadedSnapshot.tableCount()
      );
    }
    catch (RuntimeException exception) {
      snapshot.set(null);
      status.set(new SchemaInitializationStatus(
          SchemaState.FAILED,
          exception.getMessage(),
          startedAt,
          Instant.now(),
          "SCHEMA_INITIALIZATION_FAILED",
          0,
          0
      ));
      log.error("Schema initialization failed", exception);
    }
  }

  public SchemaInitializationStatus currentStatus() {
    return status.get();
  }

  public Optional<SchemaSnapshot> currentSnapshot() {
    return Optional.ofNullable(snapshot.get());
  }

  public boolean isReady() {
    return status.get().state() == SchemaState.READY;
  }

  private void validateRequiredConfiguration() {
    if (!metadataApiProperties.enabled()) {
      throw new SchemaInitializationException("Metadata API integration must be enabled");
    }
    if (metadataApiProperties.baseUrl() == null || metadataApiProperties.baseUrl().isBlank()) {
      throw new SchemaInitializationException("Metadata API base URL must be configured");
    }
    if (metadataApiProperties.environment() == null || metadataApiProperties.environment().isBlank()) {
      throw new SchemaInitializationException("Metadata API environment must be configured");
    }
  }
}
