package com.texttoquery.metadata;

import com.texttoquery.config.MetadataApiProperties;
import com.texttoquery.schema.DatasetMetadata;
import com.texttoquery.schema.SchemaSnapshot;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class StubMetadataGateway implements MetadataGateway {

  @Override
  public SchemaSnapshot loadSchemaSnapshot(MetadataApiProperties properties) {
    List<String> allowedTables = properties.tables() == null ? List.of() : List.copyOf(properties.tables());
    List<DatasetMetadata> datasets = List.of(new DatasetMetadata("default", List.of()));

    return new SchemaSnapshot(
        properties.baseUrl(),
        properties.environment(),
        allowedTables,
        datasets,
        Instant.now(),
        true
    );
  }
}
