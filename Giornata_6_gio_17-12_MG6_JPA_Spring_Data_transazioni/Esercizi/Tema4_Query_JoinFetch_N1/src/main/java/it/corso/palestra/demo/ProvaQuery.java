package it.corso.palestra.demo;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import it.corso.palestra.repository.AbbonamentoRepository;
import it.corso.palestra.repository.IscrittoRepository;

// Qui si provano le query: gira all'avvio, dopo CaricaDati
@Component
@Order(2)
public class ProvaQuery implements CommandLineRunner {

	private final AbbonamentoRepository abbonamenti;
	private final IscrittoRepository iscritti;

	public ProvaQuery(AbbonamentoRepository abbonamenti, IscrittoRepository iscritti) {
		this.abbonamenti = abbonamenti;
		this.iscritti = iscritti;
	}

	@Override
	public void run(String... args) {
		// TODO Facile: stampare tipo e scadenza degli abbonamenti attivi di Anna (id 1)

		// TODO Difficile: stampare i nomi restituiti dalle due query di IscrittoRepository.
		// Stampare solo i nomi (e al massimo il numero di abbonamenti), non le entità intere
	}
}
