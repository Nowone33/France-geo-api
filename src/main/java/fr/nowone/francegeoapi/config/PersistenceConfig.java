package fr.nowone.francegeoapi.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;

@Configuration
@EnableJpaRepositories(basePackages = "fr.nowone.francegeoapi.infrastructure.database.sql.repository")
@EnableMongoRepositories(basePackages = "fr.nowone.francegeoapi.infrastructure.database.mongo.repository")

public class PersistenceConfig {
}
