package it.corso.palestra.demo;

import it.corso.palestra.dto.AbbonamentoJson;
import it.corso.palestra.model.Iscritto;
import it.corso.palestra.model.Livello;
import it.corso.palestra.model.Sottoscrizione;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.util.List;

// MG5 Tema 2: il JSON senza HTTP, con il bean di Jackson 3
@Component
public class ProvaJson implements CommandLineRunner {

	private final ObjectMapper mapper;

	public ProvaJson(ObjectMapper mapper) {
		this.mapper = mapper;
	}

	@Override
	public void run(String... args) {
		Iscritto anna = new Iscritto("P001", "Anna Verdi", 1995, Livello.PRINCIPIANTE);
		LocalDate scadenza = LocalDate.of(2027, 1, 6);

		System.out.println(mapper.writeValueAsString(anna));                        // enum come testo
		System.out.println(mapper.writeValueAsString(List.of(anna, anna)));         // lista → array
		System.out.println(mapper.writeValueAsString(new Sottoscrizione("P001", scadenza)));   // data ISO

		// data dd/MM/yyyy, nome diverso, campo interno escluso, campo null assente
		System.out.println(mapper.writeValueAsString(
				new AbbonamentoJson("P001", scadenza, "paga in contanti", null)));

		// in ingresso il campo interno viene ignorato
		System.out.println(mapper.readValue(
				"{\"tessera\":\"P001\",\"scadenza\":\"06/01/2027\",\"noteSegreteria\":\"intrusa\"}",
				AbbonamentoJson.class));
	}
}
