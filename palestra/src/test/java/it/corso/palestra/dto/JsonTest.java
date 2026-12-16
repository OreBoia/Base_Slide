package it.corso.palestra.dto;

import it.corso.palestra.model.Iscritto;
import org.junit.jupiter.api.Test;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// I tre JSON di MG5 Tema 2 - Difficile, senza HTTP
class JsonTest {

	// come in Spring Boot, i campi sconosciuti vengono ignorati
	private final JsonMapper mapper = JsonMapper.builder()
			.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
			.build();

	@Test
	void jsonValido() {
		Iscritto i = leggi("""
				{"codice":"P009","nome":"Ugo Rosa","anno":1990,"livello":"AVANZATO"}""");
		assertEquals("P009", i.codice());
	}

	@Test
	void campoInPiuIgnorato() {
		Iscritto i = leggi("""
				{"codice":"P009","nome":"Ugo Rosa","anno":1990,"livello":"AVANZATO","vip":true}""");
		assertEquals("Ugo Rosa", i.nome());
	}

	@Test
	void codiceVuotoRifiutatoDalRecord() {
		assertThrows(JacksonException.class, () -> leggi("""
				{"codice":"","nome":"Ugo Rosa","anno":1990,"livello":"AVANZATO"}"""));
	}

	private Iscritto leggi(String json) {
		return mapper.readValue(json, Iscritto.class);
	}
}
