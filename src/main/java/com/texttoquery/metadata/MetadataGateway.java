package com.texttoquery.metadata;

import com.texttoquery.config.MetadataApiProperties;
import com.texttoquery.schema.SchemaSnapshot;

public interface MetadataGateway {

  SchemaSnapshot loadSchemaSnapshot(MetadataApiProperties properties);
}
