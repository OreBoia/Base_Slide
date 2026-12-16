package it.corso.palestra.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

	@Bean
	public OpenAPI palestraOpenApi() {
		return new OpenAPI().info(new Info()
				.title("Palestra API")
				.version("1.0")
				.description("API degli iscritti, degli abbonamenti e delle iscrizioni ai corsi"));
	}
}
