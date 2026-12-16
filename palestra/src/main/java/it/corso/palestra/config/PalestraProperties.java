package it.corso.palestra.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

// Proprietà palestra.* raggruppate in un record (MG4 Tema 4)
@Validated
@ConfigurationProperties(prefix = "palestra")
public record PalestraProperties(
		@NotBlank String nome,
		@Positive int maxIscritti,
		@Positive int maxCorsiPerIscritto) {
}
