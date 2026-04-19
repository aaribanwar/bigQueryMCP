package com.texttoquery.metadata;

import com.texttoquery.config.MetadataApiProperties;
import com.texttoquery.schema.ColumnMetadata;
import com.texttoquery.schema.DatasetMetadata;
import com.texttoquery.schema.SchemaSnapshot;
import com.texttoquery.schema.TableMetadata;
import tools.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.util.List;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

@Service
public class StubMetadataGateway implements MetadataGateway {

  private static final String FIXTURE_PATH = "metadata/tables.json";
  private final ObjectMapper objectMapper;

  public StubMetadataGateway(ObjectMapper objectMapper) {
    this.objectMapper = objectMapper;
  }

  @Override
  public SchemaSnapshot loadSchemaSnapshot(MetadataApiProperties properties) {
    FixtureMetadataFile fixtureMetadataFile = readFixtureFile();
    List<TableMetadata> tableMetadata = fixtureMetadataFile.tables().stream()
        .map(this::toTableMetadata)
        .toList();
    List<String> allowedTables = properties.tables() == null || properties.tables().isEmpty()
        ? tableMetadata.stream().map(TableMetadata::tableName).toList()
        : List.copyOf(properties.tables());
    List<DatasetMetadata> datasets = List.of(new DatasetMetadata("default", tableMetadata));

    return new SchemaSnapshot(
        properties.baseUrl(),
        properties.environment(),
        allowedTables,
        datasets,
        Instant.now(),
        true
    );
  }

  private FixtureMetadataFile readFixtureFile() {
    try (InputStream inputStream = new ClassPathResource(FIXTURE_PATH).getInputStream()) {
      return objectMapper.readValue(inputStream, FixtureMetadataFile.class);
    }
    catch (IOException exception) {
      throw new IllegalStateException("Failed to read metadata fixture file: " + FIXTURE_PATH, exception);
    }
  }

  private TableMetadata toTableMetadata(FixtureTableMetadata table) {
    String dataset = table.name().contains(".")
        ? table.name().substring(0, table.name().lastIndexOf('.'))
        : "default";

    return new TableMetadata(
        dataset,
        table.name(),
        "EXTERNAL_TABLE",
        table.description(),
        table.columns().stream()
            .map(column -> new ColumnMetadata(column.fieldname(), column.fieldtype(), true, column.fielddescription()))
            .toList(),
        table.partitionColumns() == null ? List.of() : List.copyOf(table.partitionColumns()),
        table.timestampColumns() == null ? List.of() : List.copyOf(table.timestampColumns())
    );
  }
}
