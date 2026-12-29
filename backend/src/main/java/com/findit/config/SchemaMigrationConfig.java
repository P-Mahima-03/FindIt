package com.findit.config;

import org.springframework.boot.autoconfigure.orm.jpa.EntityManagerFactoryDependsOnPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Ensures {@link LegacySchemaMigrator} runs strictly before Hibernate's
 * EntityManagerFactory initializes (and therefore before ddl-auto=update
 * and {@link DataSeeder}).
 */
@Configuration
public class SchemaMigrationConfig {

    @Bean
    public static EntityManagerFactoryDependsOnPostProcessor legacySchemaMigrationDependency() {
        return new EntityManagerFactoryDependsOnPostProcessor("legacySchemaMigrator");
    }
}
