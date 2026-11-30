package com.stockdragon.modules.task.config;

import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration
@ComponentScan(
        basePackages = {"com.stockdragon.modules.task"},
        excludeFilters = {@ComponentScan.Filter(type = FilterType.ANNOTATION, value = Configuration.class)}
)
@EntityScan(basePackages = "com.stockdragon.modules.task")
@EnableJpaRepositories(basePackages = "com.stockdragon.modules.task.repository")
public class TaskConfig {
}
