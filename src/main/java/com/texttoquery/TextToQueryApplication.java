package com.texttoquery;

import com.texttoquery.config.AuditProperties;
import com.texttoquery.config.BigQueryProperties;
import com.texttoquery.config.ExecutionPolicyProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties({
    BigQueryProperties.class,
    ExecutionPolicyProperties.class,
    AuditProperties.class
})
public class TextToQueryApplication {

  public static void main(String[] args) {
    SpringApplication.run(TextToQueryApplication.class, args);
  }

}
