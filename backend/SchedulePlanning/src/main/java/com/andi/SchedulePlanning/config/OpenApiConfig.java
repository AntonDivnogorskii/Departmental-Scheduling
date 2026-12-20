package com.andi.SchedulePlanning.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

/**
 * Заголовок страницы Swagger UI (http://localhost:8080/swagger-ui.html).
 */
@Configuration
@OpenAPIDefinition(info = @Info(
        title = "SchedulePlanning API",
        version = "0.1",
        description = "Система оперативного планирования учебного процесса кафедры"))
public class OpenApiConfig {

}