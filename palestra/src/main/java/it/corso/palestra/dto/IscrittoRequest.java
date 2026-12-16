package it.corso.palestra.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import it.corso.palestra.model.Livello;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// Cosa il client PUÒ inviare. anno è Integer: se manca, il messaggio è "obbligatorio" e non un errore di lettura
public record IscrittoRequest(
		@Schema(description = "Codice della tessera", example = "P004")
		@NotBlank(message = "Il codice è obbligatorio")
		String codice,

		@Schema(description = "Nome e cognome", example = "Marco Gialli")
		@NotBlank(message = "Il nome è obbligatorio")
		@Size(min = 3, max = 60, message = "Il nome deve avere tra 3 e 60 caratteri")
		String nome,

		@Schema(description = "Anno di nascita", example = "1990")
		@NotNull(message = "L'anno è obbligatorio")
		@Min(value = 1920, message = "L'anno non può essere precedente al 1920")
		@Max(value = 2015, message = "L'anno non può essere successivo al 2015")
		Integer anno,

		@Schema(description = "Livello di allenamento", example = "PRINCIPIANTE")
		@NotNull(message = "Il livello è obbligatorio")
		Livello livello) {
}
