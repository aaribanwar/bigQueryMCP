package com.texttoquery.validation;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class SqlReferenceExtractor {

  private static final Pattern TABLE_REFERENCE_PATTERN = Pattern.compile("\\b(?:from|join)\\s+([a-zA-Z0-9_]+(?:\\.[a-zA-Z0-9_]+)?)", Pattern.CASE_INSENSITIVE);
  private static final Pattern WHERE_OR_ON_PATTERN = Pattern.compile("\\b(?:where|and|or|on)\\s+([a-zA-Z0-9_]+)", Pattern.CASE_INSENSITIVE);

  public List<String> extractReferencedTables(String sql) {
    Set<String> tables = new LinkedHashSet<>();
    Matcher matcher = TABLE_REFERENCE_PATTERN.matcher(sql);
    while (matcher.find()) {
      tables.add(matcher.group(1));
    }
    return List.copyOf(tables);
  }

  public boolean containsSelectStar(String sql) {
    return sql.toLowerCase(Locale.ROOT).contains("select *");
  }

  public boolean containsPartitionFilter(String sql, String partitionColumn) {
    String normalized = sql.toLowerCase(Locale.ROOT);
    String loweredPartitionColumn = partitionColumn.toLowerCase(Locale.ROOT);
    Matcher matcher = WHERE_OR_ON_PATTERN.matcher(normalized);
    while (matcher.find()) {
      if (matcher.group(1).equals(loweredPartitionColumn)) {
        return true;
      }
    }
    return normalized.contains(loweredPartitionColumn + "=")
        || normalized.contains(loweredPartitionColumn + " =")
        || normalized.contains(loweredPartitionColumn + " in")
        || normalized.contains(loweredPartitionColumn + " between");
  }
}
