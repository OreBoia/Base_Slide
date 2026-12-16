package it.corso.palestra.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record IscrizioneRequest(
		@Schema(example = "P001")
		@NotBlank(message = "Il codice dell'iscritto è obbligatorio")
		String codiceIscritto,

		@Schema(example = "yoga")
		@NotBlank(message = "Il corso è obbligatorio")
		String corso) {
}
