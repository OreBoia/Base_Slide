package it.corso.palestra.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;

// Le annotazioni di Jackson cambiano la forma del JSON, non la classe (MG5 Tema 2 - Medio)
@JsonInclude(JsonInclude.Include.NON_NULL)                      // i campi null non compaiono
public record AbbonamentoJson(
		@JsonProperty("tessera") String codiceIscritto,          // nel JSON si chiama "tessera"
		@JsonFormat(pattern = "dd/MM/yyyy") LocalDate scadenza,
		@JsonIgnore String noteSegreteria,                       // non esce e non entra
		String promozione) {                                     // facoltativo
}
