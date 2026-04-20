package com.texttoquery.validation;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.texttoquery.model.validation.ValidateSqlResponse;
import com.texttoquery.schema.ColumnMetadata;
import com.texttoquery.schema.DatasetMetadata;
import com.texttoquery.schema.SchemaInitializationManager;
import com.texttoquery.schema.SchemaSnapshot;
import com.texttoquery.schema.TableMetadata;
import com.texttoquery.config.MetadataApiProperties;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class HiveSqlValidatorTests {

  private static final MetadataApiProperties PROPERTIES =
      new MetadataApiProperties("https://metadata.example", "test", List.of(), true, true);

  private static HiveSqlValidator validatorWithTables(List<TableMetadata> tables) {
    SchemaSnapshot snapshot = new SchemaSnapshot(
        "https://metadata.example",
        "test",
        tables.stream().map(TableMetadata::tableName).toList(),
        List.of(new DatasetMetadata("analytics", tables)),
        Instant.now(),
        true
    );
    SchemaInitializationManager manager = new SchemaInitializationManager(ignored -> snapshot, PROPERTIES) {
      @Override
      public boolean isReady() {
        return true;
      }

      @Override
      public Optional<SchemaSnapshot> currentSnapshot() {
        return Optional.of(snapshot);
      }
    };
    SqlReferenceExtractor extractor = new SqlReferenceExtractor();
    SchemaAwareValidationService schemaAwareValidationService = new SchemaAwareValidationService(manager, extractor);
    return new HiveSqlValidator(schemaAwareValidationService);
  }

  private static HiveSqlValidator validatorWithoutReadySchema() {
    SchemaInitializationManager manager = new SchemaInitializationManager(ignored -> {
      throw new IllegalStateException("should not be called");
    }, PROPERTIES) {
      @Override
      public boolean isReady() {
        return false;
      }
    };
    SqlReferenceExtractor extractor = new SqlReferenceExtractor();
    SchemaAwareValidationService schemaAwareValidationService = new SchemaAwareValidationService(manager, extractor);
    return new HiveSqlValidator(schemaAwareValidationService);
  }

  private static TableMetadata table(String name, List<String> partitionColumns) {
    return new TableMetadata(
        "analytics",
        name,
        "EXTERNAL_TABLE",
        "Description of " + name,
        List.of(
            new ColumnMetadata("id", "STRING", true, "id"),
            new ColumnMetadata("event_date", "STRING", true, "event date"),
            new ColumnMetadata("created_at", "TIMESTAMP", true, "created at")
        ),
        partitionColumns,
        List.of("created_at")
    );
  }

  @Test
  void selectQueryIsValid() {
    HiveSqlValidator validator = validatorWithTables(List.of(table("analytics.orders", List.of("event_date"))));
    ValidateSqlResponse response = validator.validate("SELECT col1, col2 FROM analytics.orders WHERE order_date = '2026-01-01'");

    assertTrue(response.valid());
    assertTrue(response.issues().stream().anyMatch(i -> i.code().equals("MISSING_PARTITION_FILTER")));
  }

  @Test
  void cteQueryIsValid() {
    HiveSqlValidator validator = validatorWithoutReadySchema();
    ValidateSqlResponse response = validator.validate("WITH recent AS (SELECT * FROM analytics.orders) SELECT * FROM recent");

    assertTrue(response.valid());
    assertTrue(response.issues().stream().anyMatch(i -> i.code().equals("SCHEMA_NOT_READY")));
  }

  @Test
  void selectWithLeadingWhitespaceIsValid() {
    HiveSqlValidator validator = validatorWithoutReadySchema();
    ValidateSqlResponse response = validator.validate("   SELECT 1");

    assertTrue(response.valid());
    assertTrue(response.issues().stream().anyMatch(i -> i.code().equals("SCHEMA_NOT_READY")));
  }

  @Test
  void insertIsRejected() {
    HiveSqlValidator validator = validatorWithoutReadySchema();
    ValidateSqlResponse response = validator.validate("INSERT INTO foo VALUES (1)");

    assertFalse(response.valid());
    assertTrue(response.issues().stream().anyMatch(i -> i.code().equals("READ_ONLY_POLICY")));
    assertTrue(response.issues().stream().anyMatch(i -> i.code().equals("DISALLOWED_STATEMENT")));
  }

  @Test
  void semicolonIsRejected() {
    HiveSqlValidator validator = validatorWithoutReadySchema();
    ValidateSqlResponse response = validator.validate("SELECT 1; SELECT 2");

    assertFalse(response.valid());
    assertTrue(response.issues().stream().anyMatch(i -> i.code().equals("MULTI_STATEMENT_NOT_ALLOWED")));
  }

  @Test
  void validSelectWithSemicolonIsRejected() {
    HiveSqlValidator validator = validatorWithoutReadySchema();
    // Semicolon at end of an otherwise valid SELECT is still rejected
    ValidateSqlResponse response = validator.validate("SELECT col1 FROM foo;");

    assertFalse(response.valid());
    assertTrue(response.issues().stream().anyMatch(i -> i.code().equals("MULTI_STATEMENT_NOT_ALLOWED")));
  }

  @ParameterizedTest
  @ValueSource(strings = {"update ", "delete ", "merge ", "drop ", "alter ", "create ", "truncate ", "call ", "set "})
  void bannedDmlKeywordsAreRejected(String keyword) {
    HiveSqlValidator validator = validatorWithoutReadySchema();
    // Embed the keyword inside an otherwise SELECT-starting query to isolate the DISALLOWED_STATEMENT check
    ValidateSqlResponse response = validator.validate("SELECT * FROM foo WHERE " + keyword + "x = 1");

    assertFalse(response.valid());
    assertTrue(
        response.issues().stream().anyMatch(i -> i.code().equals("DISALLOWED_STATEMENT")),
        "Expected DISALLOWED_STATEMENT for keyword: " + keyword
    );
  }

  @Test
  void responseAlwaysIncludesCaveatNote() {
    HiveSqlValidator validator = validatorWithoutReadySchema();
    ValidateSqlResponse valid = validator.validate("SELECT 1");
    ValidateSqlResponse invalid = validator.validate("DROP TABLE foo");

    assertFalse(valid.notes().isEmpty());
    assertFalse(invalid.notes().isEmpty());
  }

  @Test
  void unknownTableIsRejected() {
    HiveSqlValidator validator = validatorWithTables(List.of(table("analytics.orders", List.of("event_date"))));

    ValidateSqlResponse response = validator.validate("SELECT id FROM analytics.missing WHERE event_date = '2026-01-01'");

    assertFalse(response.valid());
    assertTrue(response.issues().stream().anyMatch(i -> i.code().equals("UNKNOWN_TABLE")));
  }

  @Test
  void selectStarProducesWarning() {
    HiveSqlValidator validator = validatorWithTables(List.of(table("analytics.orders", List.of("event_date"))));

    ValidateSqlResponse response = validator.validate("SELECT * FROM analytics.orders WHERE event_date = '2026-01-01'");

    assertTrue(response.valid());
    assertTrue(response.issues().stream().anyMatch(i -> i.code().equals("SELECT_STAR")));
  }

  @Test
  void partitionFilterAvoidsMissingPartitionWarning() {
    HiveSqlValidator validator = validatorWithTables(List.of(table("analytics.orders", List.of("event_date"))));

    ValidateSqlResponse response = validator.validate("SELECT id FROM analytics.orders WHERE event_date = '2026-01-01'");

    assertTrue(response.valid());
    assertTrue(response.issues().stream().noneMatch(i -> i.code().equals("MISSING_PARTITION_FILTER")));
  }
}
