package it.corso.palestra.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

// Il contratto dell'API, errori compresi. Il profilo dev attiva anche il bug simulato
@SpringBootTest(properties = "spring.profiles.active=dev")
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)   // dati in memoria puliti a ogni test
class ApiTest {

	private static final String VALIDO = """
			{"codice":"P004","nome":"Marco Gialli","anno":1990,"livello":"INTERMEDIO"}""";

	@Autowired
	private MockMvc mvc;

	@Test
	void letturaConFiltroEDettaglio() throws Exception {
		mvc.perform(get("/api/iscritti").param("livello", "AVANZATO"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].codice").value("P003"))
				.andExpect(jsonPath("$[0].livello").doesNotExist());
		mvc.perform(get("/api/iscritti/P001"))
				.andExpect(jsonPath("$.abbonamentoAttivo").value(true));
		mvc.perform(get("/api/iscritti/P002"))
				.andExpect(jsonPath("$.abbonamentoAttivo").value(false));
		mvc.perform(get("/api/iscritti/conteggio"))
				.andExpect(content().string("3"));
	}

	@Test
	void crudEIdempotenza() throws Exception {
		mvc.perform(json(post("/api/iscritti"), VALIDO))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", "http://localhost/api/iscritti/P004"))
				.andExpect(jsonPath("$.livelloEtichetta").value("Intermedio"));
		mvc.perform(json(post("/api/iscritti"), VALIDO)).andExpect(status().isConflict());
		mvc.perform(json(put("/api/iscritti/P004"), VALIDO)).andExpect(status().isOk());
		mvc.perform(json(put("/api/iscritti/P004"), VALIDO)).andExpect(status().isOk());
		mvc.perform(delete("/api/iscritti/P004")).andExpect(status().isNoContent());
		mvc.perform(delete("/api/iscritti/P004")).andExpect(status().isNotFound());
		mvc.perform(json(put("/api/iscritti/P004"), VALIDO)).andExpect(status().isNotFound());
	}

	@Test
	void validazioneConUnMessaggioPerCampo() throws Exception {
		mvc.perform(json(post("/api/iscritti"), """
						{"codice":"","nome":"Al","anno":2020}"""))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.campi.codice").exists())
				.andExpect(jsonPath("$.campi.nome").exists())
				.andExpect(jsonPath("$.campi.anno").exists())
				.andExpect(jsonPath("$.campi.livello").exists());
	}

	@Test
	void erroriUniformi() throws Exception {
		errore(get("/api/iscritti/X999"), 404);
		errore(get("/api/iscritti").param("livello", "ESPERTO"), 400);
		errore(get("/api/inesistente"), 404);
		errore(delete("/api/iscritti"), 405);
		errore(json(post("/api/iscritti"), "{\"codice\":"), 400);
		errore(post("/api/iscritti").contentType(MediaType.TEXT_PLAIN).content("ciao"), 415);
		errore(json(put("/api/iscritti/P001"), VALIDO), 400);       // codice diverso tra URL e body
		errore(get("/api/dev/bug"), 500);
	}

	@Test
	void iscrizioniAiCorsi() throws Exception {
		mvc.perform(iscrivi("P001", "spinning"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.postiRimasti").value(1));
		errore(iscrivi("P001", "spinning"), 409);        // già iscritto
		mvc.perform(iscrivi("P001", "yoga")).andExpect(status().isCreated());
		errore(iscrivi("P001", "pilates"), 409);         // limite di 2 corsi
		mvc.perform(iscrivi("P002", "spinning")).andExpect(status().isCreated());
		errore(iscrivi("P003", "spinning"), 409);        // posti finiti
		errore(iscrivi("P003", "boxe"), 404);
		errore(iscrivi("X999", "yoga"), 404);

		mvc.perform(delete("/api/iscritti/P001")).andExpect(status().isNoContent());
		mvc.perform(iscrivi("P003", "spinning")).andExpect(status().isCreated());   // posto liberato
	}

	@Test
	void paginaEForm() throws Exception {
		mvc.perform(get("/iscritti")).andExpect(status().isOk()).andExpect(view().name("iscritti/elenco"));
		mvc.perform(get("/iscritti/nuovo")).andExpect(status().isOk());
		mvc.perform(post("/iscritti").param("codice", "P001").param("nome", "Doppio")
						.param("anno", "1990").param("livello", "AVANZATO"))
				.andExpect(status().isOk()).andExpect(view().name("iscritti/form"));
		mvc.perform(post("/iscritti").param("anno", "abc"))
				.andExpect(status().isOk()).andExpect(view().name("iscritti/form"));
		mvc.perform(post("/iscritti").param("codice", "P004").param("nome", "Marco Gialli")
						.param("anno", "1990").param("livello", "AVANZATO"))
				.andExpect(redirectedUrl("/iscritti"));
	}

	private void errore(MockHttpServletRequestBuilder richiesta, int atteso) throws Exception {
		mvc.perform(richiesta)
				.andExpect(status().is(atteso))
				.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(atteso));
	}

	private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder richiesta, String body) {
		return richiesta.contentType(MediaType.APPLICATION_JSON).content(body);
	}

	private static MockHttpServletRequestBuilder iscrivi(String codice, String corso) {
		return json(post("/api/iscrizioni"),
				"{\"codiceIscritto\":\"" + codice + "\",\"corso\":\"" + corso + "\"}");
	}
}
